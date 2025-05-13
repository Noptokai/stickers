package com.noptokai.stickers.usecase;

import androidx.annotation.NonNull;

import com.noptokai.stickers.dao.IStickerPackDao;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.domain.entity.Sticker;
import com.noptokai.stickers.domain.entity.StickerPackWithStickers;
import com.noptokai.stickers.util.Mapper;
import com.noptokai.stickers.util.Validator;

import java.util.List;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class StickerPackUseCase implements IStickerPackUseCase {


    private final IFileStorageUseCase fileStorageUseCase;
    private final IStickerPackDao dao;
    private final Validator validator;
    private final Mapper mapper;


    @Override
    public Flowable<List<StickerPackUiState>> getAll() {
        return dao.getAll().map(mapper::toStickerPackUiStateList);
    }

    @Override
    public Single<Long> createStickerPack(@NonNull StickerPackUiState stickerPack) {
        validator.validateNewStickerPack(stickerPack);
        StickerPackWithStickers stickerPackEntity = mapper.toEntity(stickerPack);
        return dao.insert(stickerPackEntity.getStickerPack())
                .flatMap(id -> insertStickers(
                        stickerPackEntity.getStickers(),
                        id))
                .flatMap(id -> saveAssets(stickerPack, id));
    }

    @Override
    public Completable updateStickerPack(@NonNull StickerPackUiState stickerPack) {
        throw new UnsupportedOperationException("Not supported");
    }

    @Override
    public Completable deleteStickerPack(@NonNull StickerPackUiState stickerPack) {
        StickerPackWithStickers stickerPackEntity = mapper.toEntity(stickerPack);
        return fileStorageUseCase.deleteStickerPackAssets(stickerPack.getIdentifier())
                .andThen(dao.deleteStickerPackAndStickers(stickerPackEntity.getStickerPack(), stickerPackEntity.getStickers()));
    }

    private Single<Long> insertStickers(List<Sticker> stickers, long stickerPackId) {
        setStickerPackId(stickers, stickerPackId);
        return dao.insertAllStickers(stickers).toSingle(() -> stickerPackId);
    }

    private Single<Long> saveAssets(StickerPackUiState stickerPack, long stickerPackId) {
        String identifier = String.valueOf(stickerPackId);
        return fileStorageUseCase.saveTrayImageFile(stickerPack.getTrayImage(), identifier)
                .andThen(fileStorageUseCase.saveStickersFiles(stickerPack.getStickers(), identifier))
                .toSingle(() -> stickerPackId);
    }

    private void setStickerPackId(List<Sticker> stickers, long stickerPackId) {
        assert stickerPackId > 0;
        stickers.forEach(sticker -> sticker.setStickerPackId(stickerPackId));
    }

}
