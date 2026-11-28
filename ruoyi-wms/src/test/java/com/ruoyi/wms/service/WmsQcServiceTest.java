package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.WmsQcRecord;
import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.domain.WmsReceiveDetail;
import com.ruoyi.wms.domain.dto.WmsQcItemRequest;
import com.ruoyi.wms.domain.dto.WmsQcResult;
import com.ruoyi.wms.domain.dto.WmsQcSubmitRequest;
import com.ruoyi.wms.mapper.WmsPutawayTaskMapper;
import com.ruoyi.wms.mapper.WmsQcRecordMapper;
import com.ruoyi.wms.mapper.WmsReceiveDetailMapper;
import com.ruoyi.wms.mapper.WmsReceiveMapper;
import com.ruoyi.wms.service.impl.WmsQcServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsQcServiceTest {

    @Mock
    private WmsReceiveMapper receiveMapper;

    @Mock
    private WmsReceiveDetailMapper receiveDetailMapper;

    @Mock
    private WmsQcRecordMapper qcRecordMapper;

    @Mock
    private WmsPutawayTaskMapper putawayTaskMapper;

    @InjectMocks
    private WmsQcServiceImpl qcService;

    @Test
    void submitQcRejectsMissingReceive() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> qcService.submitQc(qcRequest("SH001", 10L, 5, 0, null), "qc-user"));

        assertEquals("收货单不存在", error.getMessage());
        verifyNoInteractions(qcRecordMapper, putawayTaskMapper);
    }

    @Test
    void submitQcRejectsRepeatedQcWhenReceiveNotWaiting() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(2, 1L));

        ServiceException error = assertThrows(ServiceException.class,
                () -> qcService.submitQc(qcRequest("SH001", 10L, 5, 0, null), "qc-user"));

        assertEquals("收货单状态不允许质检", error.getMessage());
        verifyNoInteractions(receiveDetailMapper, qcRecordMapper, putawayTaskMapper);
        verify(receiveMapper, never()).updateReceiveStatus(any(), any());
    }

    @Test
    void submitQcRejectsDuplicateDetails() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 5), receiveDetail(11L, 3L, "B2", 2)));
        WmsQcSubmitRequest request = qcRequest("SH001",
                qcItem(10L, 5, 0, null), qcItem(10L, 5, 0, null));

        ServiceException error = assertThrows(ServiceException.class,
                () -> qcService.submitQc(request, "qc-user"));

        assertEquals("质检明细不能重复", error.getMessage());
        verifyNoInteractions(qcRecordMapper, putawayTaskMapper);
    }

    @Test
    void submitQcRejectsIncompleteDetails() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 5), receiveDetail(11L, 3L, "B2", 2)));

        ServiceException error = assertThrows(ServiceException.class,
                () -> qcService.submitQc(qcRequest("SH001", 10L, 5, 0, null), "qc-user"));

        assertEquals("质检明细必须完整覆盖收货明细", error.getMessage());
        verifyNoInteractions(qcRecordMapper, putawayTaskMapper);
    }

    @Test
    void submitQcRejectsForeignReceiveDetail() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 5)));

        ServiceException error = assertThrows(ServiceException.class,
                () -> qcService.submitQc(qcRequest("SH001", 99L, 5, 0, null), "qc-user"));

        assertEquals("质检明细不属于收货单", error.getMessage());
        verifyNoInteractions(qcRecordMapper, putawayTaskMapper);
    }

    @Test
    void submitQcRejectsMismatchedQuantities() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 5)));

        ServiceException error = assertThrows(ServiceException.class,
                () -> qcService.submitQc(qcRequest("SH001", 10L, 4, 0, null), "qc-user"));

        assertEquals("质检数量之和必须等于实收数量", error.getMessage());
        verifyNoInteractions(qcRecordMapper, putawayTaskMapper);
        verify(receiveMapper, never()).updateReceiveStatus(any(), any());
    }

    @Test
    void submitQcRejectsConcessionHandling() {
        WmsReceive receive = receive(1, 1L);
        WmsReceiveDetail detail = receiveDetail(10L, 2L, "B1", 5);
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive);
        when(receiveDetailMapper.selectByReceiveNo("SH001")).thenReturn(List.of(detail));
        WmsQcSubmitRequest request = qcRequest("SH001", 10L, 3, 2, 2);

        ServiceException error = assertThrows(ServiceException.class,
                () -> qcService.submitQc(request, "qc-user"));

        assertEquals("不合格处理方式只能为退货或报废", error.getMessage());
        verify(putawayTaskMapper, never()).insertTask(any());
    }

    @Test
    void submitQcRejectsMissingUnqualifiedHandling() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 5)));

        ServiceException error = assertThrows(ServiceException.class,
                () -> qcService.submitQc(qcRequest("SH001", 10L, 3, 2, null), "qc-user"));

        assertEquals("不合格处理方式只能为退货或报废", error.getMessage());
        verifyNoInteractions(qcRecordMapper, putawayTaskMapper);
    }

    @Test
    void submitQcCreatesPutawayTaskAndMarksReceiveQcCompleted() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 5)));
        when(receiveMapper.updateReceiveStatus("SH001", 2)).thenReturn(1);

        qcService.submitQc(qcRequest("SH001", 10L, 5, 0, 1), "qc-user");

        ArgumentCaptor<WmsQcRecord> qcCaptor = ArgumentCaptor.forClass(WmsQcRecord.class);
        verify(qcRecordMapper).insertQcRecord(qcCaptor.capture());
        WmsQcRecord savedQc = qcCaptor.getValue();
        assertTrue(savedQc.getQcNo().startsWith("QC"));
        assertEquals("SH001", savedQc.getReceiveNo());
        assertEquals(2L, savedQc.getItemId());
        assertEquals("B1", savedQc.getBatchNo());
        assertEquals(5, savedQc.getQcQty());
        assertEquals(5, savedQc.getQualifiedQty());
        assertEquals(0, savedQc.getUnqualifiedQty());
        assertNull(savedQc.getHandleType());
        assertEquals("qc-user", savedQc.getQcUser());
        assertNotNull(savedQc.getQcTime());

        ArgumentCaptor<WmsPutawayTask> taskCaptor = ArgumentCaptor.forClass(WmsPutawayTask.class);
        verify(putawayTaskMapper).insertTask(taskCaptor.capture());
        WmsPutawayTask savedTask = taskCaptor.getValue();
        assertTrue(savedTask.getTaskNo().startsWith("SJ"));
        assertEquals(1, savedTask.getSourceType());
        assertEquals("SH001", savedTask.getSourceNo());
        assertEquals(2L, savedTask.getItemId());
        assertEquals("B1", savedTask.getBatchNo());
        assertEquals(5, savedTask.getQty());
        assertEquals(1, savedTask.getStatus());
        verify(receiveMapper).updateReceiveStatus("SH001", 2);
    }

    @Test
    void submitQcCompletesReceiveWhenAllItemsAreScrapped() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 5)));
        when(receiveMapper.updateReceiveStatus("SH001", 3)).thenReturn(1);

        WmsQcResult result = qcService.submitQc(qcRequest("SH001", 10L, 0, 5, 3), "qc-user");

        assertTrue(result.getTaskNos().isEmpty());
        verify(qcRecordMapper).insertQcRecord(org.mockito.ArgumentMatchers.argThat(record ->
                record.getQualifiedQty() == 0 && record.getUnqualifiedQty() == 5
                        && record.getHandleType() == 3 && record.getQcQty() == 5));
        verify(putawayTaskMapper, never()).insertTask(any());
        verify(receiveMapper).updateReceiveStatus("SH001", 3);
    }

    @Test
    void submitQcDoesNotCreateTaskForZeroQualifiedQuantity() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 0)));
        when(receiveMapper.updateReceiveStatus("SH001", 3)).thenReturn(1);

        WmsQcResult result = qcService.submitQc(qcRequest("SH001", 10L, 0, 0, null), "qc-user");

        assertTrue(result.getTaskNos().isEmpty());
        verify(qcRecordMapper).insertQcRecord(org.mockito.ArgumentMatchers.argThat(record ->
                record.getQcQty() == 0 && record.getQualifiedQty() == 0
                        && record.getUnqualifiedQty() == 0));
        verify(putawayTaskMapper, never()).insertTask(any());
        verify(receiveMapper).updateReceiveStatus("SH001", 3);
    }

    @Test
    void submitQcReturnsGeneratedQcAndTaskNumbers() {
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(1, 1L));
        when(receiveDetailMapper.selectByReceiveNo("SH001"))
                .thenReturn(List.of(receiveDetail(10L, 2L, "B1", 5)));
        when(receiveMapper.updateReceiveStatus("SH001", 2)).thenReturn(1);

        WmsQcResult result = qcService.submitQc(qcRequest("SH001", 10L, 4, 1, 1), "qc-user");

        ArgumentCaptor<WmsQcRecord> qcCaptor = ArgumentCaptor.forClass(WmsQcRecord.class);
        ArgumentCaptor<WmsPutawayTask> taskCaptor = ArgumentCaptor.forClass(WmsPutawayTask.class);
        verify(qcRecordMapper).insertQcRecord(qcCaptor.capture());
        verify(putawayTaskMapper).insertTask(taskCaptor.capture());
        assertEquals(List.of(qcCaptor.getValue().getQcNo()), result.getQcNos());
        assertEquals(List.of(taskCaptor.getValue().getTaskNo()), result.getTaskNos());
        assertEquals(4, taskCaptor.getValue().getQty());
        assertEquals(1, qcCaptor.getValue().getHandleType());
    }

    @Test
    void getQcDelegatesToMapper() {
        WmsQcRecord expected = new WmsQcRecord();
        when(qcRecordMapper.selectQcRecordById(1L)).thenReturn(expected);

        assertSame(expected, qcService.getQc(1L));
    }

    @Test
    void listQcUsesQueryConditions() {
        WmsQcRecord query = new WmsQcRecord();
        List<WmsQcRecord> expected = List.of(new WmsQcRecord());
        when(qcRecordMapper.selectQcRecordList(query)).thenReturn(expected);

        assertSame(expected, qcService.listQc(query));
    }

    private WmsReceive receive(int status, Long id) {
        WmsReceive receive = new WmsReceive();
        receive.setId(id);
        receive.setReceiveNo("SH001");
        receive.setStatus(status);
        return receive;
    }

    private WmsReceiveDetail receiveDetail(Long id, Long itemId, String batchNo, int receivedQty) {
        WmsReceiveDetail detail = new WmsReceiveDetail();
        detail.setId(id);
        detail.setReceiveNo("SH001");
        detail.setItemId(itemId);
        detail.setBatchNo(batchNo);
        detail.setReceivedQty(receivedQty);
        return detail;
    }

    private WmsQcSubmitRequest qcRequest(String receiveNo, Long receiveDetailId, int qualifiedQty,
                                         int unqualifiedQty, Integer handleType) {
        return qcRequest(receiveNo, qcItem(receiveDetailId, qualifiedQty, unqualifiedQty, handleType));
    }

    private WmsQcSubmitRequest qcRequest(String receiveNo, WmsQcItemRequest... records) {
        WmsQcSubmitRequest request = new WmsQcSubmitRequest();
        request.setReceiveNo(receiveNo);
        request.setRecords(List.of(records));
        return request;
    }

    private WmsQcItemRequest qcItem(Long receiveDetailId, int qualifiedQty, int unqualifiedQty,
                                    Integer handleType) {
        WmsQcItemRequest item = new WmsQcItemRequest();
        item.setReceiveDetailId(receiveDetailId);
        item.setQualifiedQty(qualifiedQty);
        item.setUnqualifiedQty(unqualifiedQty);
        item.setHandleType(handleType);
        return item;
    }
}
