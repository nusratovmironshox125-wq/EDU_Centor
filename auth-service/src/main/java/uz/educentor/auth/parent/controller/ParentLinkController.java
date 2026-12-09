package uz.educentor.auth.parent.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.auth.parent.service.ParentLinkService;
import uz.educentor.auth.user.dto.UserResponse;
import uz.educentor.common.api.ResponseFactory;

import java.util.List;
import java.util.UUID;

@Tag(name = "Parent links")
@RestController
@RequestMapping("/api/v1/users/{parentId}/children")
@RequiredArgsConstructor
public class ParentLinkController {

    private final ParentLinkService parentLinks;
    private final ResponseFactory responses;

    @Operation(summary = "Link a parent to a student")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Linked"),
            @ApiResponse(responseCode = "400", description = "Wrong roles"),
            @ApiResponse(responseCode = "409", description = "Already linked")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{studentId}")
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<Void> link(@PathVariable UUID parentId, @PathVariable UUID studentId) {
        parentLinks.link(parentId, studentId);
        return responses.ok(null);
    }

    @Operation(summary = "Unlink a parent from a student")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Unlinked"),
            @ApiResponse(responseCode = "404", description = "No such link")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@PathVariable UUID parentId, @PathVariable UUID studentId) {
        parentLinks.unlink(parentId, studentId);
    }

    @Operation(summary = "Children of a parent (admin, or the parent)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Another parent")
    })
    @PreAuthorize("hasAnyRole('ADMIN', 'PARENT')")
    @GetMapping
    public uz.educentor.common.api.ApiResponse<List<UserResponse>> children(@PathVariable UUID parentId) {
        return responses.ok(parentLinks.children(parentId));
    }
}
