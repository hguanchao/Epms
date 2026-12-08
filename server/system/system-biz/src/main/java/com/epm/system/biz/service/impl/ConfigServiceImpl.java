package com.epm.system.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.BeanUtil;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.jdbc.base.ServiceImpl;
import com.epm.common.jdbc.provider.Page;
import com.epm.system.api.dto.ConfigDTO;
import com.epm.system.api.dto.query.ConfigQuery;
import com.epm.system.api.entity.Config;
import com.epm.system.api.vo.ConfigVO;
import com.epm.system.biz.mapper.ConfigMapper;
import com.epm.system.biz.service.IConfigService;
import com.epm.system.biz.wrapper.ConfigWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConfigServiceImpl extends ServiceImpl<ConfigMapper, Config> implements IConfigService {

    @Override
    public IPage<ConfigVO> pageList(ConfigQuery body) {
        ConfigWrapper wrapper = ConfigWrapper.build();
        IPage<Config> pages = page(Page.create(body), wrapper.lambda(body));
        return wrapper.pageVo(pages);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(ConfigDTO body) {
        Config config = BeanUtil.copy(body, Config.class);
        // 校验配置键名唯一，重复会导致按键取值不确定
        long count = count(Wrappers.<Config>lambdaQuery()
                .eq(Config::getCode, config.getCode())
                .ne(ObjUtil.isNotEmpty(config.getId()), Config::getId, config.getId()));
        if (count > IntConst.ZERO) {
            throw new ServiceException("配置键名[" + config.getCode() + "]已存在");
        }
        return saveOrUpdate(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的配置");
        }
        return removeByIds(ids);
    }
}
