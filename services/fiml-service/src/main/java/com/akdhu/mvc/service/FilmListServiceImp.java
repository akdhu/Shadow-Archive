package com.akdhu.mvc.service;

import cn.hutool.core.bean.BeanUtil;
import com.akdhu.mvc.dao.database.DBFilmMapper;
import com.akdhu.mvc.dao.elasticsearch.ESFilmMapper;
import com.akdhu.mvc.model.es.ClientFilmFormDTO;
import com.akdhu.mvc.model.db.DBMovieDTO;
import com.akdhu.mvc.model.es.ESFilmDTO;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.service.search.paging.ESSearchPaging;
import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.integration.smb.session.SmbSession;
import org.springframework.integration.smb.session.SmbSessionFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import static com.akdhu.mvc.constannts.Constant.MATCH_ALL;
import static com.akdhu.mvc.constannts.Constant.PAGE_SIZE;

@Service
public class FilmListServiceImp extends ESSearchPaging implements FilmListService{



    @Resource
    private ESFilmMapper esFilmMapper;

    @Resource
    private SmbSessionFactory smbFactory;

    @Resource
    private DBFilmMapper dbFilmMapper;


    private static final String COVER_IMG_PATH = "CoverImg";

    @Value("${file-listService.file-service-path}")
    private String filesServicePath = null;

    public static final long BEGIN_TIMESTAMP =1787678315L;

    public static final int MOVE_BIT = 32;

    @Override
    public Page<ESSearchResultDTO> getFilmList(int page) throws JsonProcessingException {
        int pageNum = page - 1;
        int from = pageNum*PAGE_SIZE;
        return super.doSearchWithPage(null, MATCH_ALL,from,PAGE_SIZE,pageNum, ESSearchResultDTO.class,"id","title","cover_url");
    }

    @Transactional(rollbackFor = RuntimeException.class)
    @Override
    public void addFilm(ClientFilmFormDTO filmForm) {

        // 上传文件服务器
        MultipartFile coverFile = filmForm.getCoverFile();
        String coverURL = uploadFile(coverFile);

        //  将影片详情写入数据库
        // TODO 给数据库Title添加唯一索引
        DBMovieDTO dbMovieDTO = BeanUtil.copyProperties(filmForm, DBMovieDTO.class,"coverFile");
        dbMovieDTO.setCoverUrl(coverURL);
        dbFilmMapper.insert(dbMovieDTO);

        // 建立ES查询文档

        Long dbId = dbMovieDTO.getId();
        ESFilmDTO esFilmDTO = BeanUtil.copyProperties(dbMovieDTO, ESFilmDTO.class,"id");
        // 生成ID
        esFilmDTO.setId(
                createUniESId()
        );

        esFilmDTO.setDbId(dbId);
        esFilmDTO.setRating(0.0);
        esFilmDTO.setRateCount(0L);



        esFilmMapper.save(esFilmDTO);


    }

    public Long createUniESId(){
        LocalDateTime now = LocalDateTime.now();
        long epoch = now.toEpochSecond(ZoneOffset.UTC);
        now.format(DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss"));

        return epoch - BEGIN_TIMESTAMP;
    }

    private String uploadFile(MultipartFile coverFile) {
        // 生成唯一文件名
        String originalName = coverFile.getOriginalFilename();
        String sufix =originalName.substring(originalName.lastIndexOf("."));
        String newFileName = UUID.randomUUID() + sufix;

        // 将文件上传到SMB服务器
        try(SmbSession session = smbFactory.getSession()) {
            String path = COVER_IMG_PATH+"/"+newFileName;
            session.write(coverFile.getBytes(),path);
        } catch (IOException e) {
            throw new RuntimeException("文件上传失败", e);
        }
        // TODO  FILES_SERVICE_URL 可能为空
        return filesServicePath+newFileName;
    }
}
