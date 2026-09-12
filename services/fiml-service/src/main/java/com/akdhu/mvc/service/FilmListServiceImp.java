package com.akdhu.mvc.service;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.mvc.dao.elasticsearch.ESFilmMapper;
import com.akdhu.mvc.model.ClientFilmFormDTO;
import com.akdhu.mvc.model.DBMovieDTO;
import com.akdhu.mvc.model.ESFilmDTO;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.integration.smb.session.SmbSession;
import org.springframework.integration.smb.session.SmbSessionFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Service
public class FilmListServiceImp implements FilmListService{


    @Resource
    ESFilmMapper esFilmMapper;

    @Resource
    SmbSessionFactory smbFactory;

    private static final String COVER_IMG_PATH = "CoverImg";

    @Value("${file-listService.file-service-path}")
    private static final String FILES_SERVICE_URL = null;

    @Override
    public Page<ESFilmDTO> getFilmList(int page) {
        Sort sort = Sort.by(Sort.Direction.DESC, "db_id");
        PageRequest pageRequest = PageRequest.of(page, 10,sort);
        return esFilmMapper.findAll(pageRequest);
    }

    @Override
    public void addFilm(ClientFilmFormDTO filmForm) {
        System.out.println("执行文件上传");
        // 生成唯一文件名
        MultipartFile coverFile = filmForm.getCoverFile();
        String coverURL = uploadFile(coverFile);

        // TODO 将影片详情写入数据库
        DBMovieDTO dbMovieDTO = BeanUtil.copyProperties(filmForm, DBMovieDTO.class,"coverFile");
        // TODO 建立ES查询文档


    }

    private String uploadFile(MultipartFile coverFile) {
        String originalName = coverFile.getOriginalFilename();
        String sufix =originalName.substring(originalName.lastIndexOf("."));
        String newFileName = UUID.randomUUID() + sufix;

        // 将文件上传到SMB服务器
        try(SmbSession session = smbFactory.getSession()) {
            String path = COVER_IMG_PATH+"/"+newFileName;
            session.write(coverFile.getBytes(),path);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // TODO  FILES_SERVICE_URL 可能为空
        return FILES_SERVICE_URL+newFileName;
    }
}
