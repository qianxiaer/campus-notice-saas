package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.common.SecurityUserContext;
import com.campus.notice.model.entity.SysMenu;
import com.campus.notice.service.ISysMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 动态权限菜单控制器
 */
@RestController
@RequestMapping("/api/menu")
@RequiredArgsConstructor
public class SysMenuController {

    private final ISysMenuService menuService;

    /**
     * 获取当前登录角色可访问的菜单列表
     */
    @GetMapping("/nav")
    public Result<List<SysMenu>> getNavMenus() {
        String role = SecurityUserContext.getRole();
        if (role == null) {
            role = "SCHOOL_ADMIN";
        }
        List<SysMenu> list = menuService.getMenusByRole(role);
        return Result.success(list);
    }
}
