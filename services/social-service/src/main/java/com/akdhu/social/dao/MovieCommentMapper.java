package com.akdhu.social.dao;

import com.akdhu.social.model.db.MovieComment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;

/**
* @author akdhu
* @description 针对表【movie_comment(用户评论评分表)】的数据库操作Mapper
* @createDate 2026-10-13 21:44:01
* @Entity com.akdhu.social.model.db.MovieComment
*/
public interface MovieCommentMapper extends BaseMapper<MovieComment> {

    @Insert("""
            
            INSERT INTO movie_comment (movie_id, user_id, rating, comment)
            VALUES (#{movieId}, #{userId}, #{rating},#{comment})
            ON DUPLICATE KEY UPDATE  rating = #{rating},comment=#{comment}
            """)
    void insertDuplicateComment(MovieComment comment);

}




