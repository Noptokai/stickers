package com.noptokai.stickers.usecase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.io.File;
import java.util.List;

import io.reactivex.Completable;


public interface IFileStorageUseCase {


    @Nullable
    File getFile(@NonNull String fileName, @NonNull String stickerPackId);

    Completable saveTrayImageFile(@NonNull TrayImageUiState trayImage, @NonNull String stickerPackId);

    Completable saveStickersFiles(@NonNull List<StickerUiState> stickers, @NonNull String stickerPackId);

    Completable deleteStickerPackAssets(@NonNull String stickerPackId);

}
