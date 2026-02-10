package org.ai.llmGateway.service;

import org.ai.llmGateway.dto.CreateChannelRequest;
import org.ai.llmGateway.entity.Channel;
import org.ai.llmGateway.entity.Provider;
import org.ai.llmGateway.exception.ChannelNotFoundException;
import org.ai.llmGateway.repository.ChannelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * ChannelService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class ChannelServiceTest {

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private ProviderService providerService;

    @Mock
    private HealthCheckService healthCheckService;

    @InjectMocks
    private ChannelService channelService;

    private Channel testChannel;
    private Provider testProvider;

    @BeforeEach
    void setUp() {
        testProvider = new Provider();
        testProvider.setId(1L);
        testProvider.setName("openai");
        testProvider.setProviderType("openai");
        testProvider.setEnabled(true);

        testChannel = new Channel();
        testChannel.setId(1L);
        testChannel.setName("gpt4-channel");
        testChannel.setProviderId(1L);
        testChannel.setModelAlias("gpt-4");
        testChannel.setModelName("gpt-4");
        testChannel.setWeight(100);
        testChannel.setEnabled(true);
        testChannel.setHealthStatus("healthy");
        testChannel.setCreatedAt(LocalDateTime.now());
        testChannel.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    void testGetAllChannels() {
        when(channelRepository.findAll()).thenReturn(List.of(testChannel));
        when(providerService.getProviderByNameId(1L)).thenReturn(testProvider);

        var channels = channelService.getAllChannels();

        assertNotNull(channels);
        assertEquals(1, channels.size());
        assertEquals("gpt4-channel", channels.get(0).getName());

        verify(channelRepository, times(1)).findAll();
        verify(providerService, times(1)).getProviderByNameId(1L);
    }

    @Test
    void testGetChannelById() {
        when(channelRepository.findById(1L)).thenReturn(Optional.of(testChannel));
        when(providerService.getProviderByNameId(1L)).thenReturn(testProvider);

        var response = channelService.getChannelById(1L);

        assertNotNull(response);
        assertEquals("gpt4-channel", response.getName());
        assertEquals("gpt-4", response.getModelAlias());

        verify(channelRepository, times(1)).findById(1L);
        verify(providerService, times(1)).getProviderByNameId(1L);
    }

    @Test
    void testGetChannelById_NotFound() {
        when(channelRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ChannelNotFoundException.class,
            () -> channelService.getChannelById(999L));

        verify(channelRepository, times(1)).findById(999L);
    }

    @Test
    void testGetChannelEntity() {
        when(channelRepository.findById(1L)).thenReturn(Optional.of(testChannel));

        Channel channel = channelService.getChannelEntity(1L);

        assertNotNull(channel);
        assertEquals("gpt4-channel", channel.getName());

        verify(channelRepository, times(1)).findById(1L);
    }

    @Test
    void testCreateChannel() {
        CreateChannelRequest request = new CreateChannelRequest();
        request.setName("new-channel");
        request.setProviderId(1L);
        request.setModelAlias("gpt-3.5-turbo");
        request.setModelName("gpt-3.5-turbo");
        request.setWeight(50);

        when(providerService.getProviderByNameId(1L)).thenReturn(testProvider);
        when(channelRepository.existsByModelAlias("gpt-3.5-turbo")).thenReturn(false);
        when(channelRepository.save(any(Channel.class))).thenAnswer(invocation -> {
            Channel ch = invocation.getArgument(0);
            ch.setId(2L);
            return ch;
        });

        var result = channelService.createChannel(request);

        assertNotNull(result);
        assertEquals("new-channel", result.getName());
        assertEquals(1L, result.getProviderId());
        assertEquals("gpt-3.5-turbo", result.getModelAlias());

        verify(providerService, times(1)).getProviderByNameId(1L);
        verify(channelRepository, times(1)).save(any(Channel.class));
        verify(healthCheckService, times(1)).checkChannelHealth(any());
    }

    @Test
    void testCreateChannel_ProviderNotFound() {
        CreateChannelRequest request = new CreateChannelRequest();
        request.setName("new-channel");
        request.setProviderId(999L);
        request.setModelAlias("gpt-3.5-turbo");
        request.setModelName("gpt-3.5-turbo");
        request.setWeight(50);

        when(providerService.getProviderByNameId(999L)).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
            () -> channelService.createChannel(request));

        verify(providerService, times(1)).getProviderByNameId(999L);
        verify(channelRepository, never()).save(any());
    }

    @Test
    void testUpdateChannel() {
        CreateChannelRequest request = new CreateChannelRequest();
        request.setName("updated-channel");
        request.setProviderId(1L);
        request.setModelAlias("gpt-4");
        request.setModelName("gpt-4");
        request.setWeight(150);

        when(providerService.getProviderByNameId(1L)).thenReturn(testProvider);
        when(channelRepository.findById(1L)).thenReturn(Optional.of(testChannel));
        when(channelRepository.save(any(Channel.class))).thenReturn(testChannel);

        var result = channelService.updateChannel(1L, request);

        assertNotNull(result);
        assertEquals("updated-channel", result.getName());
        assertEquals(150, result.getWeight());

        verify(channelRepository, times(1)).findById(1L);
        verify(providerService, times(1)).getProviderByNameId(1L);
        verify(channelRepository, times(1)).save(testChannel);
    }

    @Test
    void testUpdateChannel_NotFound() {
        CreateChannelRequest request = new CreateChannelRequest();
        request.setName("updated-channel");
        request.setProviderId(1L);
        request.setModelAlias("gpt-4");
        request.setModelName("gpt-4");
        request.setWeight(150);

        when(channelRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ChannelNotFoundException.class,
            () -> channelService.updateChannel(999L, request));

        verify(channelRepository, times(1)).findById(999L);
        verify(channelRepository, never()).save(any());
    }

    @Test
    void testDeleteChannel() {
        when(channelRepository.existsById(1L)).thenReturn(true);
        doNothing().when(channelRepository).deleteById(1L);

        assertDoesNotThrow(() -> channelService.deleteChannel(1L));

        verify(channelRepository, times(1)).existsById(1L);
        verify(channelRepository, times(1)).deleteById(1L);
    }

    @Test
    void testDeleteChannel_NotFound() {
        when(channelRepository.existsById(999L)).thenReturn(false);

        assertThrows(ChannelNotFoundException.class,
            () -> channelService.deleteChannel(999L));

        verify(channelRepository, times(1)).existsById(999L);
        verify(channelRepository, never()).deleteById(any());
    }

    @Test
    void testToggleChannel_Enable() {
        testChannel.setEnabled(false);
        when(channelRepository.findById(1L)).thenReturn(Optional.of(testChannel));
        when(channelRepository.save(any(Channel.class))).thenReturn(testChannel);
        when(providerService.getProviderByNameId(1L)).thenReturn(testProvider);

        var result = channelService.toggleChannel(1L, true);

        assertNotNull(result);
        assertTrue(result.getEnabled());

        verify(channelRepository, times(1)).findById(1L);
        verify(channelRepository, times(1)).save(testChannel);
    }

    @Test
    void testToggleChannel_Disable() {
        testChannel.setEnabled(true);
        when(channelRepository.findById(1L)).thenReturn(Optional.of(testChannel));
        when(channelRepository.save(any(Channel.class))).thenReturn(testChannel);
        when(providerService.getProviderByNameId(1L)).thenReturn(testProvider);

        var result = channelService.toggleChannel(1L, false);

        assertNotNull(result);
        assertFalse(result.getEnabled());

        verify(channelRepository, times(1)).findById(1L);
        verify(channelRepository, times(1)).save(testChannel);
    }

    @Test
    void testGetChannelByModelAlias() {
        when(channelRepository.findByModelAlias("gpt-4")).thenReturn(Optional.of(testChannel));

        var result = channelService.getChannelByModelAlias("gpt-4");

        assertNotNull(result);
        assertEquals("gpt4-channel", result.getName());

        verify(channelRepository, times(1)).findByModelAlias("gpt-4");
    }

    @Test
    void testGetChannelByModelAlias_NotFound() {
        when(channelRepository.findByModelAlias("unknown-model")).thenReturn(Optional.empty());

        var result = channelService.getChannelByModelAlias("unknown-model");

        assertNull(result);

        verify(channelRepository, times(1)).findByModelAlias("unknown-model");
    }

    @Test
    void testGetEnabledChannels() {
        testChannel.setEnabled(true);
        when(channelRepository.findByEnabledTrue()).thenReturn(List.of(testChannel));
        when(providerService.getProviderByNameId(1L)).thenReturn(testProvider);

        var channels = channelService.getEnabledChannels();

        assertNotNull(channels);
        assertEquals(1, channels.size());
        assertTrue(channels.get(0).getEnabled());

        verify(channelRepository, times(1)).findByEnabledTrue();
    }

    @Test
    void testGetHealthyEnabledChannels() {
        testChannel.setEnabled(true);
        testChannel.setHealthStatus("healthy");
        when(channelRepository.findByEnabledTrueAndHealthStatus("healthy"))
            .thenReturn(List.of(testChannel));

        var channels = channelService.getHealthyEnabledChannels();

        assertNotNull(channels);
        assertEquals(1, channels.size());
        assertTrue(channels.get(0).getEnabled());
        assertEquals("healthy", channels.get(0).getHealthStatus());

        verify(channelRepository, times(1)).findByEnabledTrueAndHealthStatus("healthy");
    }
}
