package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsAsn;
import com.ruoyi.wms.domain.WmsAsnDetail;
import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.domain.WmsReceiveDetail;
import com.ruoyi.wms.domain.dto.WmsReceiveCreateRequest;
import com.ruoyi.wms.domain.dto.WmsReceiveDetailRequest;
import com.ruoyi.wms.mapper.WmsAsnDetailMapper;
import com.ruoyi.wms.mapper.WmsAsnMapper;
import com.ruoyi.wms.mapper.WmsReceiveDetailMapper;
import com.ruoyi.wms.mapper.WmsReceiveMapper;
import com.ruoyi.wms.service.impl.WmsReceiveServiceImpl;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsReceiveServiceTest {

    @Mock
    private WmsAsnMapper asnMapper;

    @Mock
    private WmsAsnDetailMapper asnDetailMapper;

    @Mock
    private WmsReceiveMapper receiveMapper;

    @Mock
    private WmsReceiveDetailMapper receiveDetailMapper;

    @InjectMocks
    private WmsReceiveServiceImpl receiveService;

    @Test
    void submitReceiveRejectsMissingAsn() {
        when(asnMapper.selectByNoForUpdate("YY001")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> receiveService.submitReceive(receiveRequest(receiveItem(1L, 5)), "receiver"));

        assertEquals("预约单不存在", error.getMessage());
        verify(receiveMapper, never()).insertReceive(any());
    }

    @Test
    void submitReceiveRejectsAsnNotWaitingForReceive() {
        WmsAsn asn = waitingAsn();
        asn.setStatus(2);
        when(asnMapper.selectByNoForUpdate("YY001")).thenReturn(asn);

        ServiceException error = assertThrows(ServiceException.class,
                () -> receiveService.submitReceive(receiveRequest(receiveItem(1L, 5)), "receiver"));

        assertEquals("预约单状态不允许收货", error.getMessage());
        verify(receiveMapper, never()).insertReceive(any());
    }

    @Test
    void submitReceiveRejectsDuplicateDetails() {
        when(asnMapper.selectByNoForUpdate("YY001")).thenReturn(waitingAsn());
        when(asnDetailMapper.selectByAsnNo("YY001")).thenReturn(List.of(detail(1L), detail(2L)));

        ServiceException error = assertThrows(ServiceException.class,
                () -> receiveService.submitReceive(receiveRequest(
                        receiveItem(1L, 5), receiveItem(1L, 5)), "receiver"));

        assertEquals("收货明细不能重复", error.getMessage());
        verify(receiveMapper, never()).insertReceive(any());
    }

    @Test
    void submitReceiveRejectsIncompleteDetails() {
        WmsAsn asn = new WmsAsn();
        asn.setAsnNo("YY001");
        asn.setWarehouseId(1L);
        asn.setSupplierId(2L);
        asn.setStatus(1);
        when(asnMapper.selectByNoForUpdate("YY001")).thenReturn(asn);
        when(asnDetailMapper.selectByAsnNo("YY001")).thenReturn(List.of(detail(1L), detail(2L)));
        WmsReceiveCreateRequest request = new WmsReceiveCreateRequest();
        request.setAsnNo("YY001");
        request.setDetails(List.of(receiveItem(1L, 5)));

        ServiceException error = assertThrows(ServiceException.class,
                () -> receiveService.submitReceive(request, "receiver"));

        assertEquals("收货明细必须完整覆盖预约明细", error.getMessage());
        verify(receiveMapper, never()).insertReceive(any());
    }

    @Test
    void submitReceiveRejectsForeignAsnDetail() {
        when(asnMapper.selectByNoForUpdate("YY001")).thenReturn(waitingAsn());
        when(asnDetailMapper.selectByAsnNo("YY001")).thenReturn(List.of(detail(1L)));

        ServiceException error = assertThrows(ServiceException.class,
                () -> receiveService.submitReceive(receiveRequest(receiveItem(99L, 5)), "receiver"));

        assertEquals("收货明细不属于预约单", error.getMessage());
        verify(receiveMapper, never()).insertReceive(any());
    }

    @Test
    void submitReceiveRejectsDifferenceWithoutReason() {
        when(asnMapper.selectByNoForUpdate("YY001")).thenReturn(waitingAsn());
        when(asnDetailMapper.selectByAsnNo("YY001")).thenReturn(List.of(detail(1L)));

        ServiceException error = assertThrows(ServiceException.class,
                () -> receiveService.submitReceive(receiveRequest(receiveItem(1L, 4)), "receiver"));

        assertEquals("存在数量差异时必须填写差异原因", error.getMessage());
        verify(receiveMapper, never()).insertReceive(any());
    }

    @Test
    void receiveDetailRejectsNegativeQuantityThroughDtoValidation() {
        WmsReceiveDetailRequest detail = receiveItem(1L, -1);

        try (ValidatorFactory factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            Set<ConstraintViolation<WmsReceiveDetailRequest>> violations = validator.validate(detail);
            assertTrue(violations.stream().anyMatch(violation ->
                    "receivedQty".equals(violation.getPropertyPath().toString())));
        }
    }

    @Test
    void submitReceiveCopiesAsnFieldsAndCalculatesTotalQuantity() {
        Date receiveTime = new Date(1700000000000L);
        WmsAsnDetail first = detail(1L);
        first.setItemId(10L);
        first.setExpectQty(5);
        first.setBatchNo("B01");
        WmsAsnDetail second = detail(2L);
        second.setItemId(20L);
        second.setExpectQty(3);
        second.setBatchNo(null);
        when(asnMapper.selectByNoForUpdate("YY001")).thenReturn(waitingAsn());
        when(asnDetailMapper.selectByAsnNo("YY001")).thenReturn(List.of(first, second));
        when(asnMapper.updateAsnStatus("YY001", 2)).thenReturn(1);
        WmsReceiveDetailRequest firstRequest = receiveItem(1L, 4);
        firstRequest.setDiffReason("少收一件");
        WmsReceiveCreateRequest request = receiveRequest(firstRequest, receiveItem(2L, 3));
        request.setReceiveTime(receiveTime);

        String receiveNo = receiveService.submitReceive(request, "receiver");

        assertTrue(receiveNo.matches("SH\\d{14}[0-9A-F]{10}"));
        assertTrue(receiveNo.length() <= 32);
        ArgumentCaptor<WmsReceive> receiveCaptor = ArgumentCaptor.forClass(WmsReceive.class);
        verify(receiveMapper).insertReceive(receiveCaptor.capture());
        WmsReceive savedReceive = receiveCaptor.getValue();
        assertEquals(receiveNo, savedReceive.getReceiveNo());
        assertEquals("YY001", savedReceive.getAsnNo());
        assertEquals(1L, savedReceive.getWarehouseId());
        assertEquals(2L, savedReceive.getSupplierId());
        assertEquals(receiveTime, savedReceive.getReceiveTime());
        assertEquals(7, savedReceive.getTotalQty());
        assertEquals(1, savedReceive.getStatus());
        assertEquals("receiver", savedReceive.getCreateBy());
        verify(receiveDetailMapper).insertBatch(argThat(details -> details.size() == 2
                && receiveNo.equals(details.get(0).getReceiveNo())
                && details.get(0).getItemId().equals(10L)
                && "B01".equals(details.get(0).getBatchNo())
                && details.get(0).getExpectQty().equals(5)
                && details.get(0).getReceivedQty().equals(4)
                && "少收一件".equals(details.get(0).getDiffReason())
                && details.get(0).getDiffQty() == null
                && details.get(1).getItemId().equals(20L)
                && details.get(1).getExpectQty().equals(3)
                && details.get(1).getReceivedQty().equals(3)));
        verify(asnMapper).updateAsnStatus("YY001", 2);
    }

    @Test
    void getReceiveLoadsDetails() {
        WmsReceive receive = new WmsReceive();
        receive.setReceiveNo("SH001");
        List<WmsReceiveDetail> details = List.of(new WmsReceiveDetail());
        when(receiveMapper.selectReceiveById(1L)).thenReturn(receive);
        when(receiveDetailMapper.selectByReceiveNo("SH001")).thenReturn(details);

        WmsReceive result = receiveService.getReceive(1L);

        assertSame(receive, result);
        assertSame(details, result.getDetails());
    }

    @Test
    void getReceiveReturnsNullWithoutLoadingDetailsWhenMasterMissing() {
        when(receiveMapper.selectReceiveById(1L)).thenReturn(null);

        assertNull(receiveService.getReceive(1L));

        verify(receiveDetailMapper, never()).selectByReceiveNo(any());
    }

    @Test
    void listReceiveUsesQueryConditions() {
        WmsReceive query = new WmsReceive();
        List<WmsReceive> expected = List.of(new WmsReceive());
        when(receiveMapper.selectReceiveList(query)).thenReturn(expected);

        assertSame(expected, receiveService.listReceive(query));
    }

    @Test
    void updateReceiveStatusDelegatesToMapper() {
        when(receiveMapper.updateReceiveStatus("SH001", 2)).thenReturn(1);

        assertEquals(1, receiveService.updateReceiveStatus("SH001", 2));

        verify(receiveMapper).updateReceiveStatus("SH001", 2);
    }

    private WmsAsn waitingAsn() {
        WmsAsn asn = new WmsAsn();
        asn.setAsnNo("YY001");
        asn.setWarehouseId(1L);
        asn.setSupplierId(2L);
        asn.setStatus(1);
        return asn;
    }

    private WmsAsnDetail detail(Long id) {
        WmsAsnDetail detail = new WmsAsnDetail();
        detail.setId(id);
        detail.setAsnNo("YY001");
        detail.setItemId(10L);
        detail.setExpectQty(5);
        detail.setBatchNo("B01");
        return detail;
    }

    private WmsReceiveCreateRequest receiveRequest(WmsReceiveDetailRequest... details) {
        WmsReceiveCreateRequest request = new WmsReceiveCreateRequest();
        request.setAsnNo("YY001");
        request.setDetails(List.of(details));
        return request;
    }

    private WmsReceiveDetailRequest receiveItem(Long asnDetailId, int receivedQty) {
        WmsReceiveDetailRequest detail = new WmsReceiveDetailRequest();
        detail.setAsnDetailId(asnDetailId);
        detail.setReceivedQty(receivedQty);
        return detail;
    }
}
