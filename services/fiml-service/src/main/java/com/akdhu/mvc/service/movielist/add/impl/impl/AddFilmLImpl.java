package com.akdhu.mvc.service.movielist.add.impl.impl;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.mvc.constannts.Constant;
import com.akdhu.mvc.dao.database.DBFilmMapper;
import com.akdhu.mvc.dao.elasticsearch.ESFilmMapper;
import com.akdhu.mvc.model.db.DBMovieDTO;
import com.akdhu.mvc.model.es.ClientFilmFormDTO;
import com.akdhu.mvc.model.es.ESFilmDTO;
import com.akdhu.mvc.service.movielist.add.AddFilm;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.integration.smb.session.SmbSession;
import org.springframework.integration.smb.session.SmbSessionFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Service
public class AddFilmLImpl implements AddFilm {
    @Resource
    private ESFilmMapper esFilmMapper;

    @Resource
    private SmbSessionFactory smbFactory;

    @Resource
    private DBFilmMapper dbFilmMapper;


    @Value("${file-listService.file-service-path}")
    private String filesServicePath = null;

    @Transactional(rollbackFor = RuntimeException.class)
    @Override
    public void add(ClientFilmFormDTO filmForm) {
        log.info("添加电影");

        log.info("将文件上次文件服务器");
        // 上传文件服务器
        MultipartFile coverFile = filmForm.getCoverFile();
        String coverURL = uploadFile(coverFile);


        //  将影片详情写入数据库
        // TODO 给数据库Title添加唯一索引
        DBMovieDTO dbMovieDTO = BeanUtil.copyProperties(filmForm, DBMovieDTO.class,"coverFile");
        dbMovieDTO.setCoverUrl(coverURL);
        log.info("数据库写入 ->{}",dbMovieDTO.toString());
        dbFilmMapper.insert(dbMovieDTO);

        // 建立ES查询文档

        Long dbId = dbMovieDTO.getId();
        ESFilmDTO esFilmDTO = BeanUtil.copyProperties(dbMovieDTO, ESFilmDTO.class,"id");
        // 生成ID
        esFilmDTO.setId(
                dbId
        );

        esFilmDTO.setRating(0.0);
        esFilmDTO.setRateCount(0L);

        log.info("建立ES查询文档，id ->{}",esFilmDTO.getId());

        esFilmMapper.save(esFilmDTO);

        log.info("完成");


    }

    private String uploadFile(MultipartFile coverFile) {
        // 生成唯一文件名
        String originalName = coverFile.getOriginalFilename();
        String sufix =originalName.substring(originalName.lastIndexOf("."));
        String newFileName = UUID.randomUUID() + sufix;
        log.info("生成文件名 ->{}",newFileName);
        // 将文件上传到SMB服务器
        try(SmbSession session = smbFactory.getSession()) {
            String path = Constant.COVER_IMG_PATH+"/"+newFileName;
            session.write(coverFile.getBytes(),path);
        } catch (IOException e) {
            log.error("文件上传失败 ->{}",e.getMessage() );
            throw new RuntimeException(e);
        }
        // TODO  FILES_SERVICE_URL 可能为空
        return filesServicePath+newFileName;
    }

}
