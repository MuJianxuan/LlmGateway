package org.ai.llmGateway.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ai.llmGateway.dto.*;
import org.ai.llmGateway.service.ChannelService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 渠道管理控制器
 * 提供渠道的CRUD操作
 */
@Slf4j
@RestController
@RequestMapping("/admin/api/channels")
@RequiredArgsConstructor
public class ChannelController {

    private final ChannelService channelService;

    @GetMapping
    public ResponseEntity<List<ChannelResponse>> getAllChannels() {
        log.info("Getting all channels");
        List<ChannelResponse> channels = channelService.getAllChannels();
        return ResponseEntity.ok(channels);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChannelResponse> getChannel(@PathVariable Long id) {
        log.info("Getting channel: id={}", id);
        ChannelResponse channel = channelService.getChannelById(id);
        return ResponseEntity.ok(channel);
    }

    @PostMapping
    public ResponseEntity<ChannelResponse> createChannel(@Valid @RequestBody CreateChannelRequest request) {
        log.info("Creating channel: {}", request.getName());
        ChannelResponse channel = channelService.createChannel(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(channel);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ChannelResponse> updateChannel(
            @PathVariable Long id,
            @Valid @RequestBody CreateChannelRequest request) {
        log.info("Updating channel: id={}", id);
        ChannelResponse channel = channelService.updateChannel(id, request);
        return ResponseEntity.ok(channel);
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<ChannelResponse> toggleChannel(
            @PathVariable Long id,
            @RequestParam Boolean enabled) {
        log.info("Toggling channel: id={}, enabled={}", id, enabled);
        ChannelResponse channel = channelService.toggleChannel(id, enabled);
        return ResponseEntity.ok(channel);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChannel(@PathVariable Long id) {
        log.info("Deleting channel: id={}", id);
        channelService.deleteChannel(id);
        return ResponseEntity.noContent().build();
    }
}
