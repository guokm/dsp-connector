package org.tds.enterprise.app.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.tds.enterprise.domain.applicationform.application.ApplicationFormService;
import org.tds.enterprise.domain.applicationform.contract.dto.ApplicationAttachmentSaveDTO;
import org.tds.enterprise.domain.applicationform.contract.dto.ApplicationItemSaveDTO;
import org.tds.enterprise.foundation.api.ApiResponse;

/**
 * 申请详情接口。
 */
@RestController
@RequestMapping("/api/enterprise-space/application-form")
@Tag(name = "申请详情", description = "申请项、附件和执行记录接口")
public class ApplicationFormController {
    private final ApplicationFormService applicationFormService;

    public ApplicationFormController(ApplicationFormService applicationFormService) {
        this.applicationFormService = applicationFormService;
    }

    @GetMapping("/detail")
    @Operation(summary = "查询申请详情")
    public ApiResponse<?> detail(@RequestParam String applicationOrderNo) {
        return ApiResponse.success(applicationFormService.getDetail(applicationOrderNo));
    }

    @PostMapping("/item/save")
    @Operation(summary = "新增申请项")
    public ApiResponse<?> saveItem(@Valid @RequestBody ApplicationItemSaveDTO command) {
        return ApiResponse.success(applicationFormService.saveItem(command));
    }

    @PutMapping("/item/update")
    @Operation(summary = "更新申请项")
    public ApiResponse<?> updateItem(@Valid @RequestBody ApplicationItemSaveDTO command) {
        return ApiResponse.success(applicationFormService.updateItem(command));
    }

    @DeleteMapping("/item/delete")
    @Operation(summary = "删除申请项")
    public ApiResponse<Void> deleteItem(@RequestParam String itemId) {
        applicationFormService.deleteItem(itemId);
        return ApiResponse.success(null);
    }

    @PostMapping("/attachment/save")
    @Operation(summary = "新增申请附件")
    public ApiResponse<?> saveAttachment(@Valid @RequestBody ApplicationAttachmentSaveDTO command) {
        return ApiResponse.success(applicationFormService.saveAttachment(command));
    }

    @PutMapping("/attachment/update")
    @Operation(summary = "更新申请附件")
    public ApiResponse<?> updateAttachment(@Valid @RequestBody ApplicationAttachmentSaveDTO command) {
        return ApiResponse.success(applicationFormService.updateAttachment(command));
    }

    @DeleteMapping("/attachment/delete")
    @Operation(summary = "删除申请附件")
    public ApiResponse<Void> deleteAttachment(@RequestParam String attachmentId) {
        applicationFormService.deleteAttachment(attachmentId);
        return ApiResponse.success(null);
    }
}
