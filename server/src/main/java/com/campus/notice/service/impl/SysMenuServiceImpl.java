package com.campus.notice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.notice.mapper.SysMenuMapper;
import com.campus.notice.model.entity.SysMenu;
import com.campus.notice.service.ISysMenuService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 动态系统菜单服务实现
 */
@Service
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements ISysMenuService {

    @Override
    public List<SysMenu> getMenusByRole(String role) {
        List<SysMenu> all = list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getStatus, 1)
                .orderByAsc(SysMenu::getSortOrder));

        return all.stream()
                .filter(m -> {
                    String scope = m.getRoleScope();
                    if ("ALL".equalsIgnoreCase(scope)) {
                        return true;
                    }
                    if (scope != null) {
                        for (String r : scope.split(",")) {
                            if (r.trim().equalsIgnoreCase(role)) {
                                return true;
                            }
                        }
                    }
                    return false;
                })
                .toList();
    }
}
