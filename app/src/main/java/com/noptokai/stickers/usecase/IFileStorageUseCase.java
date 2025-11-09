package com.noptokai.stickers.usecase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import io.reactivex.Completable;
import io.reactivex.Single;


public interface IFileStorageUseCase {


    @Nullable
    File getFile(@NonNull String fileName, @NonNull String stickerPackId);

    Single<Path> saveTempImage(@NonNull String fileName, String stickerPackId, byte[] content);

    Completable deleteFile(@NonNull String fileName, String stickerPackId, boolean temp) throws IOException;

    Completable deleteTrayImageIfExists(String identifier, boolean temp) throws IOException;

    Completable deleteStickerPackAssets(@NonNull String stickerPackId);

    Completable renameNewStickerPackDir(@NonNull String stickerPackId);

    Single<Path> moveTempFile(String fileName, @NonNull String stickerPackId);

    Completable deleteTempDir(String stickerPackId);

    String getUpdatedFileNameIfExists(@NonNull String fileName, String stickerPackId, boolean temp);

}
