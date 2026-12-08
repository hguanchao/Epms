package com.epm.system.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.epm.system.api.entity.Dict;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DictMapper extends BaseMapper<Dict> {
}