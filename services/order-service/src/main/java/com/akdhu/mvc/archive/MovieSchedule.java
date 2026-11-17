package com.akdhu.mvc.archive;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.mvc.constant.Constants;
import com.akdhu.mvc.dao.OrderTableMapper;
import com.akdhu.mvc.dao.ScheduleSeatMapper;
import com.akdhu.mvc.dao.archive.OrderTableArchiveMapper;
import com.akdhu.mvc.dao.archive.ScheduleArchiveMapper;
import com.akdhu.mvc.dao.archive.ScheduleMapper;
import com.akdhu.mvc.model.db.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.BatchResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/*
 * 排片表的归档
 * 将排片结束时间超过1个月的排场归档至 movie_schedule_archive 中
 * 用"小批量 + 主键删除 + 周期性执行"来化解"DELETE 锁表"的风险
 * */
@Slf4j
@Component
public class MovieSchedule {
    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ScheduleArchiveMapper scheduleArchiveMapper;

    @Autowired
    private ScheduleMapper scheduleMapper;

    @Autowired
    private OrderTableMapper orderTableMapper;

    @Autowired
    private OrderTableArchiveMapper orderTableArchiveMapper;

    @Autowired
    private ScheduleSeatMapper seatMapper;

    @Transactional
    @Scheduled(cron = "0 0 3 L * ?")
    public void archived() {
        String lockVal = String.valueOf(Thread.currentThread().threadId());
        log.info("获取线程锁:{}", lockVal);
        Boolean lock = redisTemplate.opsForValue().setIfAbsent(
                Constants.ARCHIVE_LOCK + "schedule",
                lockVal,
                10,
                TimeUnit.MINUTES
        );

        if (Boolean.FALSE.equals(lock)) {
            log.warn("正在处理排片归档");
            return;
        }

        try {
            // 拉取超过1个月的排场
            java.util.Date archiveLine = getArchiveLine();
            List<Integer> scheduleIds = List.of();

            List<MovieScheduleDTO> scheduleDTOS;
            do {
                scheduleDTOS = getScheduleDTOS(archiveLine);
                if (scheduleDTOS == null) break;

                // 归档排片表
                if (scheduleExtracted(scheduleDTOS)) return;

                // 删除原表中条目
                log.info("清理原表中的条目");
                scheduleIds = scheduleDTOS.stream().map(MovieScheduleDTO::getId).collect(Collectors.toList());
                delOriginalRow(scheduleIds);


            } while (!scheduleDTOS.isEmpty());


            // 处理订单表
            if (scheduleIds.isEmpty()) {
                log.warn("无可归档的排片, 跳过订单查询");
                return;
            }
            List<OrderTableDTO> orderTableDTOS;
            do {

                orderTableDTOS = selectPassData(archiveLine, scheduleIds);
                if (orderTableDTOS == null) break;

                // 归档订单表
                orderExtracted(orderTableDTOS);

                // 删除原表中的数据
                delOriginRowFromOrder(orderTableDTOS);

            } while (!orderTableDTOS.isEmpty());

            // 处理座位表
            log.info("删除座位表");
            seatMapper.delete(new LambdaQueryWrapper<ScheduleSeatDTO>()
                    .eq(ScheduleSeatDTO::getStatus, 1)
                    .in(ScheduleSeatDTO::getScheduleId, scheduleIds)
            );

            log.info("处理完成");


        } catch (RuntimeException e) {

            log.error("归档失败，原因:{}", e.getCause().toString());
            throw new RuntimeException(e);

        } finally {
            // 释放锁
            log.info("判断释放可以释放锁");
            String unLockKey = redisTemplate.opsForValue().get(Constants.ARCHIVE_LOCK + "schedule");
            if (lockVal.equals(unLockKey)) {
                log.info("成功，释放归档锁");
                redisTemplate.delete(Constants.ARCHIVE_LOCK + "schedule");
            } else {
                log.warn("释放锁失败，锁已被其他线程持有");
            }
        }


    }

    @Nullable
    private List<MovieScheduleDTO> getScheduleDTOS(java.util.Date archiveLine) {
        log.info("查询排场结束超过1个月的影片, archiveLine ->{}", archiveLine);
        List<MovieScheduleDTO> scheduleDTOS = scheduleMapper.selectList(new LambdaQueryWrapper<MovieScheduleDTO>()
                .le(MovieScheduleDTO::getSaleEndTime, archiveLine)
                .eq(MovieScheduleDTO::getIsDelete, 0).last("LIMIT 500")
        );

        if (scheduleDTOS.isEmpty()) {
            log.info("没有过期排场结束归档");
            return null;
        }
        return scheduleDTOS;
    }
    /*
    * 设置归档线
    * */
    @NonNull
    private static java.util.Date getArchiveLine() {
        LocalDate today = LocalDate.now();
        LocalDate firstDayOfMonth = today.minusDays(today.getDayOfMonth() - 1);
        LocalDateTime lastMonth = firstDayOfMonth.minusDays(1).atTime(23, 59, 59); // 退回到上一月最后一天
        java.util.Date archiveLine = Date.from(lastMonth.atZone(ZoneId.systemDefault()).toInstant());
        return archiveLine;
    }

    private void delOriginRowFromOrder(List<OrderTableDTO> orderTableDTOS) {
        log.info("删除热表中的数据");
        List<Long> orderIds = orderTableDTOS.stream().map(OrderTableDTO::getId).toList();
        int orderDelAffRow = orderTableMapper.deleteByIds(orderIds);

        if (orderDelAffRow != orderIds.size()) {
            log.error("删除失败，期望:{},实际:{}", orderIds.size(), orderDelAffRow);
            throw new RuntimeException();
        }
        log.info("订单归档成功,影响条目:{}", orderDelAffRow);
    }

    private void orderExtracted(List<OrderTableDTO> orderTableDTOS) {
        log.info("归档订单表");
        List<OrderTableArchiveDTO> orderTableArchiveDTOS = BeanUtil.copyToList(orderTableDTOS, OrderTableArchiveDTO.class);
        orderTableArchiveDTOS.forEach(o -> o.setStatus(4)); // 将订单状态置为4:已失效
        List<BatchResult> orderBatchResult = orderTableArchiveMapper.insert(orderTableArchiveDTOS);


        int orderAffectRow = orderBatchResult.stream().mapToInt(br -> Arrays.stream(br.getUpdateCounts()).sum()).sum(); // 取出影响行数
        if (orderAffectRow != orderTableArchiveDTOS.size()) {
            log.error("归档失败，期望:{},实际:{}", orderTableArchiveDTOS.size(), orderAffectRow);
            throw new RuntimeException();
        }
    }

    @Nullable
    private List<OrderTableDTO> selectPassData(java.util.Date archiveLine, List<Integer> ids) {
        log.info("查询创建超过1个月的订单");

        List<OrderTableDTO> orderTableDTOS = orderTableMapper.selectList(new LambdaQueryWrapper<OrderTableDTO>()
                .le(OrderTableDTO::getCreateTime, archiveLine)
                .in(OrderTableDTO::getScheduleId, ids).last("LIMIT 500")
        );
        if (orderTableDTOS.isEmpty()) {
            log.warn("没有创建超过1个月的订单");
            return null;
        }
        return orderTableDTOS;
    }

    private void delOriginalRow(List<Integer> ids) {
        int affectRowForDel = scheduleMapper.deleteByIds(ids);

        if (affectRowForDel != ids.size()) {
            log.error("原表条目清理失败，期望:{},实际:{}", ids.size(), affectRowForDel);
            throw new RuntimeException();
        }
    }

    private boolean scheduleExtracted(List<MovieScheduleDTO> scheduleDTOS) {
        log.info("处理查询出来的影片将排片状态置为已下架 状态码:0");
        scheduleDTOS.forEach(dto -> dto.setStatus(0));

        List<MovieScheduleArchiveDTO> scheduleArchiveDTOS = BeanUtil.copyToList(scheduleDTOS, MovieScheduleArchiveDTO.class);
        for (MovieScheduleArchiveDTO scheduleArchiveDTO : scheduleArchiveDTOS) {
            System.out.println(scheduleArchiveDTO.toString());
        }
        log.info("插入排片归档列表");
        if (scheduleArchiveDTOS.isEmpty()) {
            log.error("scheduleArchiveDTO 数据为空插入失败");
            return true;
        }
        List<BatchResult> affectRow = scheduleArchiveMapper.insert(scheduleArchiveDTOS);

        int affectSum = affectRow.stream().mapToInt(br -> Arrays.stream(br.getUpdateCounts()).sum()).sum();

        if (affectSum != scheduleArchiveDTOS.size()) {
            log.error("归档条目丢失，期望:{},实际:{}", scheduleArchiveDTOS.size(), affectRow);
            throw new RuntimeException();
        }
        log.info("排片归档成功,影响条目:{}", affectSum);
        return false;
    }
}
