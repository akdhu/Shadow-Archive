package com.akdhu.auth.model.databasedto;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import org.springframework.cglib.core.Local;

import java.time.LocalTime;
import java.util.List;

@TableName("user")
@Data
public class DBUserDTO{
    private Long id;
    @TableField("username")
    private String userName;
    private String password;
    private String phone;
    private String avatarUrl; // 头像URL
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> favGenres; // 偏好类型
    private Integer role; // 0-普通用户，1-管理员
    private Integer status;  // 状态：0-正常，1-冻结，2-注销'
    private LocalTime createTime; // 创建时间
    private LocalTime updateTime; // 更新时间
    private Integer isDeleted;// 逻辑删除0-未删除，1-已删除

}
