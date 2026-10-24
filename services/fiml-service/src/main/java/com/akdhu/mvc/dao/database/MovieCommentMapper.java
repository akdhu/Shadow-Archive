package com.akdhu.mvc.dao.database;

import com.akdhu.mvc.model.db.DBMovieDTO;
import com.akdhu.mvc.model.db.MovieCommentDTO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

/**
* @author akdhu
* @description 针对表【movie_comment(用户评论评分表)】的数据库操作Mapper
* @createDate 2026-10-13 21:44:01
* @Entity com.akdhu.social.model.db.MovieComment
*/
public interface MovieCommentMapper extends BaseMapper<MovieCommentDTO> {

    @Select("""
                        SELECT ROUND(AVG(${column})*2)/2 AS rating ,COUNT(*) AS count
            FROM movie_comment
            WHERE movie_id=#{movieId}
              AND is_deleted=0
            """)
    MovieCommentDTO computeSingleAVG(String column, Long movieId);
}




