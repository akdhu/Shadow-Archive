package com.akdhu.social.dao;

import com.akdhu.social.model.db.CommentWithUserDTO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface CommentWithUserMapper extends BaseMapper<CommentWithUserDTO> {

    @Select("""
            SELECT u.username,c.comment,c.rating FROM movie_comment AS c
                LEFT JOIN user AS u on c.user_id = u.id
            WHERE c.movie_id=#{movieId} AND c.is_deleted=0
            """)
    Page<CommentWithUserDTO> selectCommentDto(Page<CommentWithUserDTO> page, @Param("movieId") Long movieId);
}
