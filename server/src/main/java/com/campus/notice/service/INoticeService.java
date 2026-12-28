package com.campus.notice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.campus.notice.model.dto.NoticeAckDTO;
import com.campus.notice.model.dto.NoticeSendDTO;
import com.campus.notice.model.entity.NoticeRecord;
import com.campus.notice.model.vo.NoticeDetailVO;

import java.util.List;

/**
 * 校园大屏通知与展示回执服务接口
 */
public interface INoticeService extends IService<NoticeRecord> {

    /**
     * 教师发起通知投送 (DFA敏感词过滤、入库、WebSocket毫秒级推送大屏)
     */
    NoticeDetailVO sendNotice(NoticeSendDTO dto);

    /**
     * 教室大屏展示并播报完毕后上报 ACK 展示回执
     */
    void handleAck(NoticeAckDTO ackDTO);

    /**
     * 撤回指定通知 (向所有对应大屏下发 RECALL 紧急隐藏指令)
     */
    void recallNotice(Long noticeId, Long teacherId);

    /**
     * 查询指定通知详情及其实时大屏回执清单
     */
    NoticeDetailVO getNoticeDetail(Long noticeId);

    /**
     * 查询教师本人的发信历史记录
     */
    List<NoticeDetailVO> getTeacherNoticeHistory(Long teacherId, Long schoolId);
}
