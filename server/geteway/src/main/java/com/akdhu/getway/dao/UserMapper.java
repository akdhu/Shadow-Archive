package com.akdhu.getway.dao;

import com.akdhu.model.model.databasedto.DBUserDTO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.springframework.stereotype.Repository;

@Repository
public interface UserMapper extends BaseMapper<DBUserDTO> {
}
