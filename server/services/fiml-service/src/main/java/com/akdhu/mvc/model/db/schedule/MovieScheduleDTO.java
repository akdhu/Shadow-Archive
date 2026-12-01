package com.akdhu.mvc.model.db.schedule;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import lombok.Data;

/**
 * @TableName movie_schedule
 */
@TableName(value = "movie_schedule")
@Data
public class MovieScheduleDTO {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Long movieId;

    private LocalDate date;

    private LocalTime time;

    private Integer price;

    private Integer hallId;

    /**
     * 排场状态
     * 0=已下架  1=待开售  2=售卖中  3=已售罄/停售  4=已开场  5=已结束
     */
    private Integer status;

    /** 开售时间（精确到秒），可空，空表示立即开售 */
    private LocalDateTime saleStartTime;
    /** 停售时间 = 开场时间 - 15min，冗余存储以便索引查询 */
    private LocalDateTime saleEndTime;

}