package com.noptokai.stickers.usecase;

import androidx.annotation.NonNull;

import com.noptokai.stickers.domain.StickerOperation;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;

public interface IStickerPackUseCase {

    Flowable<List<StickerPackUiState>> getAll();

    Single<Long> createStickerPack(@NonNull StickerPackUiState stickerPack);

    Flowable<StickerUiState> saveTempStickers(List<StickerUiState> stickers, String stickerPackId);

    Completable removeTempStickers(List<StickerUiState> stickers, String stickerPackId);

    Single<TrayImageUiState> saveTempTrayImage(TrayImageUiState trayImage, String stickerPackId) throws IOException;

    Single<StickerPackUiState> updateStickerPack(
            @NonNull StickerPackUiState stickerPack,
            boolean updateStickerPack,
            boolean updatedTrayImage,
            Map<StickerUiState, StickerOperation> stickersChangeRegistry);

    Completable deleteStickerPack(@NonNull StickerPackUiState stickerPack);

    Completable deleteTempDir(String stickerPackId);

}
