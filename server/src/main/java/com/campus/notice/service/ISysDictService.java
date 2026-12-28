package com.campus.notice.service;

import com.campus.notice.model.entity.SysDictData;
import com.campus.notice.model.entity.SysDictType;

import java.util.List;

/**
 * 数据字典管理服务接口
 */
public interface ISysDictService {

    /**
     * 获取所有字典类型列表
     */
    List<SysDictType> getDictTypes();

    /**
     * 根据字典类型获取数据字典项列表
     */
    List<SysDictData> getDictDataList(String dictType);

    /**
     * 添加数据字典项
     */
    void addDictData(SysDictData data);

    /**
     * 删除数据字典项
     */
    void deleteDictData(Long id);
}
