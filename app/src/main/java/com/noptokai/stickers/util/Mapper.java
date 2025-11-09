package com.noptokai.stickers.util;

import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.noptokai.stickers.domain.entity.Sticker;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.domain.entity.StickerPack;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.domain.entity.StickerPackWithStickers;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;
import com.noptokai.stickers.provider.CustomStickerContentProvider;

import java.util.List;
import java.util.stream.Collectors;


public class Mapper {


    public Mapper() {
    }

    public StickerPackWithStickers toEntity(@NonNull StickerPackUiState stickerPack) {
        long stickerPackId = TextUtils.isEmpty(stickerPack.getIdentifier()) ? 0 : Long.parseLong(stickerPack.getIdentifier());
        List<Sticker> stickerEntities = toEntityStickerList(stickerPack.getStickers(), stickerPackId);
        return new StickerPackWithStickers(
                new StickerPack(
                        stickerPackId,
                        stickerPack.getName(),
                        stickerPack.getPublisher(),
                        stickerPack.getTrayImage().getFileName(),
                        stickerPack.isAnimatedStickerPack()),
                stickerEntities);
    }

    public StickerPack toEntityIgnoreStickers(@NonNull StickerPackUiState stickerPack) {
        long stickerPackId = TextUtils.isEmpty(stickerPack.getIdentifier()) ? 0 : Long.parseLong(stickerPack.getIdentifier());
        return new StickerPack(
                stickerPackId,
                stickerPack.getName(),
                stickerPack.getPublisher(),
                stickerPack.getTrayImage().getFileName(),
                stickerPack.isAnimatedStickerPack());
    }

    public Sticker toEntity(@NonNull StickerUiState sticker, long stickerPackId) {
        return new Sticker(sticker.getId(), sticker.getFileName(), stickerPackId);
    }

    public List<Sticker> toEntityStickerList(@NonNull List<StickerUiState> stickers, long stickerPackId) {
        return stickers.stream()
                .map(sticker -> toEntity(sticker, stickerPackId))
                .collect(Collectors.toList());
    }

    public StickerPackUiState toUiState(@NonNull StickerPackWithStickers stickerPackEntity) {
        StickerPack stickerPack = stickerPackEntity.getStickerPack();
        String id = String.valueOf(stickerPack.getId());
        String trayImageFileName = stickerPack.getTrayImageFile();
        Uri trayImageUri = CustomStickerContentProvider.getAssetUri(id, trayImageFileName);

        return new StickerPackUiState(
                id,
                stickerPack.getName(),
                stickerPack.getPublisher(),
                new TrayImageUiState(
                        stickerPack.getTrayImageFile(),
                        trayImageUri,
                        false),
                toStickerUiStateList(stickerPackEntity.getStickers(), stickerPack.getId()),
                stickerPack.isAnimatedStickerPack(),
                stickerPack.isWhitelisted());
    }

    public StickerUiState toUiState(@NonNull Sticker sticker, long stickerPackId) {
        String stickerFileName = sticker.getImageFileName();
        return new StickerUiState(
                sticker.getId(),
                stickerFileName,
                CustomStickerContentProvider.getAssetUri(String.valueOf(stickerPackId), stickerFileName)
        );
    }

    public List<StickerPackUiState> toStickerPackUiStateList(@NonNull List<StickerPackWithStickers> stickerPacks) {
        return stickerPacks.stream().map(this::toUiState).collect(Collectors.toList());
    }

    public List<StickerUiState> toStickerUiStateList(@NonNull List<Sticker> stickers, long stickerPackId) {
        return stickers.stream().map(sticker -> toUiState(sticker, stickerPackId)).collect(Collectors.toList());
    }

}
