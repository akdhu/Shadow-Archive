package com.akdhu.mvc.model.db;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DBMovieStartDTO {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("movie_id")
    private Long movieId;         // 关联到 movie 表

    @TableField("user_id")
    private Long userId;          // 关联到 user 表

    private Double rating;        // 用户评分 (0-10)

    private String comment;       // 评论内容

    @TableField("is_deleted")
    private Integer isDeleted;
}
