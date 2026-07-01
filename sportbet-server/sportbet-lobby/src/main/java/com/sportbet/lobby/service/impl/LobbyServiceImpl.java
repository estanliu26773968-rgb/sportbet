package com.sportbet.lobby.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.lobby.domain.entity.LobbyCategory;
import com.sportbet.lobby.domain.entity.LobbyProvider;
import com.sportbet.lobby.domain.entity.LobbyRecommend;
import com.sportbet.lobby.domain.vo.LobbyCategoryVO;
import com.sportbet.lobby.domain.vo.LobbyProviderVO;
import com.sportbet.lobby.domain.vo.LobbyRecommendVO;
import com.sportbet.lobby.mapper.LobbyCategoryMapper;
import com.sportbet.lobby.mapper.LobbyProviderMapper;
import com.sportbet.lobby.mapper.LobbyRecommendMapper;
import com.sportbet.lobby.service.LobbyService;
import com.sportbet.lobby.support.LobbyLabels;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LobbyServiceImpl implements LobbyService {

    private final LobbyCategoryMapper lobbyCategoryMapper;
    private final LobbyProviderMapper lobbyProviderMapper;
    private final LobbyRecommendMapper lobbyRecommendMapper;

    public LobbyServiceImpl(LobbyCategoryMapper lobbyCategoryMapper,
                            LobbyProviderMapper lobbyProviderMapper,
                            LobbyRecommendMapper lobbyRecommendMapper) {
        this.lobbyCategoryMapper = lobbyCategoryMapper;
        this.lobbyProviderMapper = lobbyProviderMapper;
        this.lobbyRecommendMapper = lobbyRecommendMapper;
    }

    @Override
    public List<LobbyCategoryVO> listCategories() {
        LambdaQueryWrapper<LobbyCategory> wrapper = new LambdaQueryWrapper<LobbyCategory>()
                .eq(LobbyCategory::getStatus, 1)
                .orderByAsc(LobbyCategory::getSortOrder, LobbyCategory::getId);
        return lobbyCategoryMapper.selectList(wrapper).stream()
                .map(this::toCategoryVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<LobbyProviderVO> listProviders(String categoryCode) {
        String code = StringUtils.hasText(categoryCode) ? categoryCode.trim() : null;
        return lobbyProviderMapper.selectByCategory(code).stream()
                .map(this::toProviderVO)
                .collect(Collectors.toList());
    }

    @Override
    public Map<String, List<LobbyRecommendVO>> listRecommend() {
        List<LobbyRecommend> rows = lobbyRecommendMapper.selectByType(null);
        Map<String, List<LobbyRecommendVO>> grouped = new LinkedHashMap<>();
        for (LobbyRecommend row : rows) {
            grouped.computeIfAbsent(row.getRecommendType(), key -> new java.util.ArrayList<>())
                    .add(toRecommendVO(row));
        }
        return grouped;
    }

    private LobbyCategoryVO toCategoryVO(LobbyCategory entity) {
        return LobbyCategoryVO.builder()
                .code(entity.getCode())
                .name(entity.getName())
                .icon(entity.getIcon())
                .sortOrder(entity.getSortOrder())
                .build();
    }

    private LobbyProviderVO toProviderVO(LobbyProvider entity) {
        return LobbyProviderVO.builder()
                .categoryCode(entity.getCategoryCode())
                .code(entity.getCode())
                .name(entity.getName())
                .logoUrl(entity.getLogoUrl())
                .status(entity.getProviderStatus())
                .statusLabel(LobbyLabels.providerStatus(entity.getProviderStatus()))
                .onlineCount(entity.getOnlineCount())
                .gameCount(entity.getGameCount())
                .liveMatchCount(entity.getLiveMatchCount())
                .todayIssueCount(entity.getTodayIssueCount())
                .hotLabel(entity.getHotLabel())
                .routePath(entity.getRoutePath())
                .build();
    }

    private LobbyRecommendVO toRecommendVO(LobbyRecommend entity) {
        return LobbyRecommendVO.builder()
                .type(entity.getRecommendType())
                .refCode(entity.getRefCode())
                .title(entity.getTitle())
                .subtitle(entity.getSubtitle())
                .imageUrl(entity.getImageUrl())
                .routePath(entity.getRoutePath())
                .build();
    }
}
