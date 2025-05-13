package com.noptokai.stickers.usecase;

import androidx.annotation.NonNull;

import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;

import java.util.List;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;

public interface IStickerPackUseCase {

    Flowable<List<StickerPackUiState>> getAll();

    Single<Long> createStickerPack(@NonNull StickerPackUiState stickerPack);

    Completable updateStickerPack(@NonNull StickerPackUiState stickerPack);

    Completable deleteStickerPack(@NonNull StickerPackUiState stickerPack);

}
