package vn.training.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.training.common.util.ResponseUtils;
import vn.training.user.dto.MeResponse;
import vn.training.user.dto.ProfileRequest;
import vn.training.user.dto.ProfileResponse;
import vn.training.user.service.ProfileService;

@Tag(name = "Me")
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class MeController {

    private final ProfileService profileService;

    @Operation(summary = "Thông tin người đang đăng nhập, kèm quyền và hồ sơ")
    @GetMapping
    public MeResponse getMe() {
        return profileService.getMe();
    }

    @Operation(summary = "Cập nhật hồ sơ của mình")
    @PutMapping("/profile")
    public ResponseEntity<ProfileResponse> updateProfile(
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch,
            @Valid @RequestBody ProfileRequest request) {
        return ResponseUtils.ok(profileService.updateMyProfile(ifMatch, request));
    }
}
