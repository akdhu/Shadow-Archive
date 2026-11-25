package com.akdhu.getway.model;

import lombok.Data;

@Data
public class RoleRule {
    private String path;
    private Integer role; // 用户权限：0 - 普通用户   1  - 管理员
}
