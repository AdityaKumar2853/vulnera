package com.vulnera.backend.service;

import com.vulnera.backend.dto.ScanRequestDto;
import com.vulnera.backend.dto.ScanRunResponseDto;

import java.util.List;
import java.util.UUID;

public interface ScanService {
    ScanRunResponseDto triggerScan(ScanRequestDto request);
    ScanRunResponseDto triggerProjectScan(UUID projectId, com.vulnera.backend.security.UserPrincipal userPrincipal);
    List<ScanRunResponseDto> getAllScans();
    ScanRunResponseDto getScanById(UUID id);
    void deleteScan(UUID id);
}
