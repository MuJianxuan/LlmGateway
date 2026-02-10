package org.ai.llmGateway.service;

import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.exception.ChannelNotFoundException;
import org.ai.llmGateway.repository.ChannelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * SchedulerService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class SchedulerServiceTest {

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private ChannelService channelService;

    @InjectMocks
    private SchedulerService schedulerService;

    private Channel channel1;
    private Channel channel2;
    private Channel channel3;

    @BeforeEach
    void setUp() {
        // Channel 1: weight 100, enabled, healthy
        channel1 = new Channel();
        channel1.setId(1L);
        channel1.setName("channel-1");
        channel1.setWeight(100);
        channel1.setEnabled(true);
        channel1.setHealthStatus("healthy");
        channel1.setProviderId(1L);
        channel1.setModelAlias("gpt-4");
        channel1.setCreatedAt(LocalDateTime.now());
        channel1.setUpdatedAt(LocalDateTime.now());

        // Channel 2: weight 200, enabled, healthy
        channel2 = new Channel();
        channel2.setId(2L);
        channel2.setName("channel-2");
        channel2.setWeight(200);
        channel2.setEnabled(true);
        channel2.setHealthStatus("healthy");
        channel2.setProviderId(1L);
        channel2.setModelAlias("gpt-4");
        channel2.setCreatedAt(LocalDateTime.now());
        channel2.setUpdatedAt(LocalDateTime.now());

        // Channel 3: weight 50, disabled
        channel3 = new Channel();
        channel3.setId(3L);
        channel3.setName("channel-3");
        channel3.setWeight(50);
        channel3.setEnabled(false);
        channel3.setHealthStatus("healthy");
        channel3.setProviderId(1L);
        channel3.setModelAlias("gpt-4");
        channel3.setCreatedAt(LocalDateTime.now());
        channel3.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    void testSelectChannel_BasicWeightedSelection() {
        List<Channel> healthyChannels = Arrays.asList(channel1, channel2);
        when(channelService.getHealthyEnabledChannels()).thenReturn(healthyChannels);

        // First call should return a valid channel
        Channel selected1 = schedulerService.selectChannel("gpt-4");
        assertNotNull(selected1);
        assertEquals("gpt-4", selected1.getModelAlias());

        // Second call
        Channel selected2 = schedulerService.selectChannel("gpt-4");
        assertNotNull(selected2);
        assertEquals("gpt-4", selected2.getModelAlias());

        // Verify repository was called
        verify(channelService, atLeastOnce()).getHealthyEnabledChannels();
    }

    @Test
    void testSelectChannel_OnlyHealthyChannels() {
        channel1.setHealthStatus("unhealthy");
        List<Channel> healthyChannels = Arrays.asList(channel2);
        when(channelService.getHealthyEnabledChannels()).thenReturn(healthyChannels);

        // Should only return channel2 (healthy)
        for (int i = 0; i < 5; i++) {
            Channel selected = schedulerService.selectChannel("gpt-4");
            assertNotNull(selected);
            assertEquals("healthy", selected.getHealthStatus(),
                "Selected channel should be healthy");
            assertEquals(2L, selected.getId());
        }

        verify(channelService, atLeastOnce()).getHealthyEnabledChannels();
    }

    @Test
    void testSelectChannel_NoHealthyChannels() {
        channel1.setHealthStatus("unhealthy");
        channel2.setHealthStatus("unhealthy");
        List<Channel> healthyChannels = Arrays.asList(channel1, channel2);
        when(channelService.getHealthyEnabledChannels()).thenReturn(healthyChannels);

        // Should return unhealthy channel when no healthy ones available
        Channel selected = schedulerService.selectChannel("gpt-4");
        assertNotNull(selected);
        assertEquals("unhealthy", selected.getHealthStatus());

        verify(channelService, times(1)).getHealthyEnabledChannels();
    }

    @Test
    void testSelectChannel_NoChannelsFound() {
        when(channelService.getHealthyEnabledChannels()).thenReturn(Collections.emptyList());

        Channel selected = schedulerService.selectChannel("unknown-model");
        assertNull(selected);

        verify(channelService, times(1)).getHealthyEnabledChannels();
    }

    @Test
    void testSelectChannel_SingleChannel() {
        List<Channel> healthyChannels = Arrays.asList(channel1);
        when(channelService.getHealthyEnabledChannels()).thenReturn(healthyChannels);

        // Should always return the single channel
        for (int i = 0; i < 5; i++) {
            Channel selected = schedulerService.selectChannel("gpt-4");
            assertNotNull(selected);
            assertEquals(1L, selected.getId());
        }

        verify(channelService, atLeastOnce()).getHealthyEnabledChannels();
    }

    @Test
    void testSelectChannel_DifferentModels() {
        Channel claudeChannel = new Channel();
        claudeChannel.setId(4L);
        claudeChannel.setName("claude-channel");
        claudeChannel.setWeight(100);
        claudeChannel.setEnabled(true);
        claudeChannel.setHealthStatus("healthy");
        claudeChannel.setModelAlias("claude-3");

        List<Channel> healthyChannels = Arrays.asList(claudeChannel);
        when(channelService.getHealthyEnabledChannels()).thenReturn(healthyChannels);

        Channel selected = schedulerService.selectChannel("claude-3");
        assertNotNull(selected);
        assertEquals("claude-3", selected.getModelAlias());
        assertEquals(4L, selected.getId());

        verify(channelService, times(1)).getHealthyEnabledChannels();
    }

    @Test
    void testSelectChannel_EqualWeights() {
        channel1.setWeight(100);
        channel2.setWeight(100);
        List<Channel> healthyChannels = Arrays.asList(channel1, channel2);
        when(channelService.getHealthyEnabledChannels()).thenReturn(healthyChannels);

        // With equal weights, both should be selected
        int channel1Count = 0;
        int channel2Count = 0;

        for (int i = 0; i < 100; i++) {
            Channel selected = schedulerService.selectChannel("gpt-4");
            if (selected.getId().equals(1L)) {
                channel1Count++;
            } else if (selected.getId().equals(2L)) {
                channel2Count++;
            }
        }

        // Both should be selected
        assertTrue(channel1Count > 0, "Channel 1 should be selected");
        assertTrue(channel2Count > 0, "Channel 2 should be selected");

        verify(channelService, atLeastOnce()).getHealthyEnabledChannels();
    }

    @Test
    void testSelectChannel_HighWeightDominance() {
        channel1.setWeight(900);
        channel2.setWeight(100);
        List<Channel> healthyChannels = Arrays.asList(channel1, channel2);
        when(channelService.getHealthyEnabledChannels()).thenReturn(healthyChannels);

        int channel1Count = 0;
        int channel2Count = 0;

        for (int i = 0; i < 100; i++) {
            Channel selected = schedulerService.selectChannel("gpt-4");
            if (selected.getId().equals(1L)) {
                channel1Count++;
            } else if (selected.getId().equals(2L)) {
                channel2Count++;
            }
        }

        // Channel 1 should be selected more often (90% vs 10%)
        assertTrue(channel1Count > channel2Count,
            "Channel 1 (weight 900) should be selected more often than channel 2 (weight 100)");

        verify(channelService, atLeastOnce()).getHealthyEnabledChannels();
    }

    @Test
    void testUpdateChannelWeights() {
        List<Channel> channels = Arrays.asList(channel1, channel2);
        when(channelRepository.findByEnabledTrue()).thenReturn(channels);

        schedulerService.updateChannelWeights();

        verify(channelRepository, times(1)).findByEnabledTrue();
    }

    @Test
    void testGetChannelStatistics() {
        when(channelService.getAllChannels()).thenReturn(Arrays.asList(
            org.ai.llmGateway.dto.ChannelResponse.builder()
                .id(1L)
                .name("channel-1")
                .build(),
            org.ai.llmGateway.dto.ChannelResponse.builder()
                .id(2L)
                .name("channel-2")
                .build()
        ));

        when(channelService.getChannelEntity(1L)).thenReturn(channel1);
        when(channelService.getChannelEntity(2L)).thenReturn(channel2);

        List<Channel> result = schedulerService.getChannelStatistics();

        assertNotNull(result);
        assertEquals(2, result.size());

        verify(channelService, times(1)).getAllChannels();
        verify(channelService, times(1)).getChannelEntity(1L);
        verify(channelService, times(1)).getChannelEntity(2L);
    }
}
