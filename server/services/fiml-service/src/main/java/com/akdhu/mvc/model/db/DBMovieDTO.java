package com.akdhu.mvc.model.db;

import com.akdhu.mvc.serialization.DBJsonTypeSerialize;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@TableName("movie")
@Data
public class DBMovieDTO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 影片名称 */
    @TableField("title")
    private String title;

    @TableField("original_title")
    private String originalTitle;

    /** 封面图片 URL（IIS 对外访问地址） */
    @TableField("cover_url")
    private String coverUrl;

    /** 影片简介 */
    private String description;

    /** 剩余票数 / 库存 */
    @TableField("ticket_count")
    private Integer ticketCount;

    /** 导演 */
    private String director;

    /** 主演列表（JSON 数组） */
    @TableField(value = "actors", typeHandler = DBJsonTypeSerialize.class)
    private List<String> actors;

    /** 类型 / 标签（JSON 数组） */
    @TableField(value = "genres", typeHandler = DBJsonTypeSerialize.class)
    private List<String> genres;

    /** 上映年份 */
    @TableField("release_year")
    private Integer releaseYear;

    @TableField("update_time")
    private LocalDateTime updateTime;

    /** 时长（分钟） */
    private Integer duration;

    /** 语言 */
    private String language;

    /** 地区 / 国家 */
    private String region;


    /** 逻辑删除：0-未删除，1-已删除 */
    @TableField("is_deleted")
    private Integer isDeleted;
}
