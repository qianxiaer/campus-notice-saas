package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.entity.SysMenu;

import java.util.List;

/**
 * 动态系统菜单服务接口
 */
public interface ISysMenuService extends IService<SysMenu> {

    /**
     * 根据角色查询可访问的动态菜单列表
     */
    List<SysMenu> getMenusByRole(String role);
}
