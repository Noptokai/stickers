package com.noptokai.stickers.usecase;

import static com.noptokai.stickers.domain.StickerOperation.ADD;
import static com.noptokai.stickers.domain.StickerOperation.REMOVE;

import android.util.Log;

import androidx.annotation.NonNull;

import com.noptokai.stickers.dao.IStickerPackDao;
import com.noptokai.stickers.domain.StickerOperation;
import com.noptokai.stickers.domain.entity.Sticker;
import com.noptokai.stickers.domain.entity.StickerPackWithStickers;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;
import com.noptokai.stickers.util.Mapper;
import com.noptokai.stickers.util.StickerPackValidator;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class StickerPackUseCase implements IStickerPackUseCase {


    private static final String TAG = "StickerPackUseCase";


    private final IFileStorageUseCase fileStorageUseCase;
    private final IStickerPackDao dao;
    private final StickerPackValidator validator;
    private final Mapper mapper;


    @Override
    public Flowable<List<StickerPackUiState>> getAll() {
        return dao.getAll().map(mapper::toStickerPackUiStateList);
    }

    @Override
    public Single<Long> createStickerPack(@NonNull StickerPackUiState stickerPack) {
        validator.validateCreation(stickerPack);
        StickerPackWithStickers stickerPackEntity = mapper.toEntity(stickerPack);
        return dao.insert(stickerPackEntity.getStickerPack())
                .flatMap(id -> insertStickers(
                        stickerPackEntity.getStickers(),
                        id))
                .flatMap(id -> saveAssets(stickerPack, id));
    }

    @Override
    public Completable updateStickerPack(
            @NonNull StickerPackUiState stickerPack,
            boolean updatedStickerPack,
            boolean updatedTrayImage,
            Map<StickerUiState, StickerOperation> stickersChangeRegistry) {

        validator.validateUpdate(stickerPack, updatedTrayImage, updatedStickers(stickersChangeRegistry));
        String stickerPackId = stickerPack.getIdentifier();
        TrayImageUiState trayImageUpdated = updatedTrayImage ? stickerPack.getTrayImage() : null;
        List<StickerUiState> removedStickers = getStickersToUpdate(stickersChangeRegistry, REMOVE);
        List<StickerUiState> addedStickers = getStickersToUpdate(stickersChangeRegistry, ADD);

        return deleteStickerEntitiesAndAssets(removedStickers, stickerPackId)
                .andThen(deleteTrayImageAsset(updatedTrayImage, stickerPackId))
                .andThen(updateStickerPack(stickerPack, updatedStickerPack || updatedTrayImage))
                .andThen(addStickersToStickerPackAndSaveStickerFiles(addedStickers, stickerPackId))
                .andThen(saveTrayImageAsset(trayImageUpdated, stickerPackId));
    }

    @Override
    public Completable deleteStickerPack(@NonNull StickerPackUiState stickerPack) {
        StickerPackWithStickers stickerPackEntity = mapper.toEntity(stickerPack);
        return fileStorageUseCase.deleteStickerPackAssets(stickerPack.getIdentifier())
                .andThen(dao.deleteStickerPackAndStickers(stickerPackEntity.getStickerPack(), stickerPackEntity.getStickers()));
    }

    private boolean updatedStickers(Map<StickerUiState, StickerOperation> stickersChangeRegistry) {
        return !stickersChangeRegistry.isEmpty();
    }

    private Completable deleteStickerEntitiesAndAssets(List<StickerUiState> stickers, String stickerPackId) {
        if (stickers != null) {
            Log.d(TAG, String.format("Deleting %d stickers", stickers.size()));
            return dao.deleteStickers(mapper.toEntityStickerList(stickers, Long.parseLong(stickerPackId)))
                    .andThen(fileStorageUseCase.deleteStickers(stickers, stickerPackId));
        }
        return Completable.complete();
    }

    private Completable deleteTrayImageAsset(boolean updateTrayImage, String stickerPackId) {
        if (updateTrayImage) {
            return fileStorageUseCase.deleteTrayImage(stickerPackId);
        }
        return Completable.complete();
    }

    private Completable saveTrayImageAsset(TrayImageUiState trayImageUiState, String stickerPackId) {
        if (trayImageUiState != null) {
            return fileStorageUseCase.saveTrayImage(trayImageUiState, stickerPackId);
        }
        return Completable.complete();
    }

    private Completable updateStickerPack(StickerPackUiState stickerPack, boolean updatedStickerPack) {
        if (updatedStickerPack) {
            return dao.updateStickerPack(mapper.toEntity(stickerPack).getStickerPack());
        }
        return Completable.complete();
    }

    private Completable addStickersToStickerPackAndSaveStickerFiles(List<StickerUiState> addedStickers, String stickerPackId) {
        if (addedStickers != null) {
            long packId = Long.parseLong(stickerPackId);
            List<Sticker> stickersToAdd = mapper.toEntityStickerList(addedStickers, packId);
            return insertStickers(stickersToAdd, packId).ignoreElement()
                    .andThen(fileStorageUseCase.saveSticker(addedStickers, stickerPackId));
        }
        return Completable.complete();
    }

    private Single<Long> insertStickers(List<Sticker> stickers, long stickerPackId) {
        if (stickerPackId != 0) {
            setStickerPackId(stickers, stickerPackId);
        }
        Log.d(TAG, String.format("Inserted %d stickers", stickers.size()));
        return dao.insertStickers(stickers).toSingle(() -> stickerPackId);
    }

    private Single<Long> saveAssets(StickerPackUiState stickerPack, long stickerPackId) {
        String identifier = String.valueOf(stickerPackId);
        return fileStorageUseCase.saveTrayImage(stickerPack.getTrayImage(), identifier)
                .andThen(fileStorageUseCase.saveSticker(stickerPack.getStickers(), identifier))
                .toSingle(() -> stickerPackId);
    }

    private List<StickerUiState> getStickersToUpdate(Map<StickerUiState, StickerOperation> stickersChangeRegistry, StickerOperation op) {
        if (!updatedStickers(stickersChangeRegistry)) {
            return null;
        }
        return stickersChangeRegistry.entrySet().stream()
                .filter(entry -> op == entry.getValue())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private void setStickerPackId(List<Sticker> stickers, long stickerPackId) {
        assert stickerPackId > 0;
        stickers.forEach(sticker -> sticker.setStickerPackId(stickerPackId));
    }

}
