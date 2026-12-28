package com.campus.notice.controller;

import com.campus.notice.common.Result;
import com.campus.notice.model.entity.SysDictData;
import com.campus.notice.model.entity.SysDictType;
import com.campus.notice.service.ISysDictService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据字典管理控制器
 */
@RestController
@RequestMapping("/api/dict")
@RequiredArgsConstructor
public class SysDictController {

    private final ISysDictService dictService;

    /**
     * 获取所有字典类型
     */
    @GetMapping("/types")
    public Result<List<SysDictType>> getDictTypes() {
        return Result.success(dictService.getDictTypes());
    }

    /**
     * 根据字典类型获取字典项列表
     */
    @GetMapping("/data/{dictType}")
    public Result<List<SysDictData>> getDictDataList(@PathVariable String dictType) {
        return Result.success(dictService.getDictDataList(dictType));
    }

    /**
     * 新增字典项
     */
    @PostMapping("/data")
    public Result<Void> addDictData(@RequestBody SysDictData data) {
        dictService.addDictData(data);
        return Result.success("字典项添加成功", null);
    }

    /**
     * 删除字典项
     */
    @DeleteMapping("/data/{id}")
    public Result<Void> deleteDictData(@PathVariable Long id) {
        dictService.deleteDictData(id);
        return Result.success("字典项删除成功", null);
    }
}
