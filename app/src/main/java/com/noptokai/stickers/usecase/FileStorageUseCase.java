package com.noptokai.stickers.usecase;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.noptokai.stickers.ui.viewmodel.uistate.ImageUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import io.reactivex.Completable;


public class FileStorageUseCase implements IFileStorageUseCase {


    private final String internalStoragePath;


    public FileStorageUseCase(@NonNull Context context) {
        this.internalStoragePath = context.getFilesDir().getPath();
    }

    @Override
    @Nullable
    public File getFile(@NonNull String fileName, @NonNull String stickerPackId) {
        Path path = Paths.get(internalStoragePath, stickerPackId, fileName);
        if (Files.exists(path) && !Files.isDirectory(path)) {
            return path.toFile();
        }
        return null;
    }

    @Override
    public Completable saveTrayImageFile(@NonNull TrayImageUiState trayImage, @NonNull String stickerPackId) {
        return Completable.fromAction(() -> createStickerPackDirIfDoesNotExist(stickerPackId))
                .andThen(saveImageFile(trayImage, stickerPackId));
    }

    @Override
    public Completable saveStickersFiles(@NonNull List<StickerUiState> stickers, @NonNull String stickerPackId) {
        Completable currentCompletable = Completable.fromAction(() -> createStickerPackDirIfDoesNotExist(stickerPackId));
        for (StickerUiState sticker : stickers) {
            currentCompletable = currentCompletable.andThen(saveImageFile(sticker, stickerPackId));
        }
        return currentCompletable;
    }

    @Override
    public Completable deleteStickerPackAssets(@NonNull String stickerPackId) {
        Completable deleteDirContents = Completable.fromAction(() -> deleteDirContents(stickerPackId));
        Completable deleteDir = Completable.fromAction(() -> deleteDir(stickerPackId));
        return deleteDirContents.andThen(deleteDir);
    }

    private void createStickerPackDirIfDoesNotExist(@NonNull String stickerPackId) throws IOException {
        Path stickerPackDir = Paths.get(internalStoragePath, stickerPackId);
        if (!Files.isDirectory(stickerPackDir)) {
            Files.createDirectory(stickerPackDir);
        }
    }

    private Completable saveImageFile(@NonNull ImageUiState image, @NonNull String stickerPackId) {
        Path path = Paths.get(internalStoragePath, stickerPackId, image.getFileName());
        return Completable.fromAction(() -> saveImageAsset(path, image.getContent()));
    }

    private void saveImageAsset(Path path, byte[] imageBytes) throws IOException {
        try (OutputStream os = Files.newOutputStream(path)) {
            os.write(imageBytes);
        }
    }

    private void deleteDirContents(@NonNull String stickerPackId) throws IOException {
        Path dir = Paths.get(internalStoragePath, stickerPackId);
        if (Files.exists(dir) && Files.isDirectory(dir)) {
            try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(dir)) {
                for (Path p : dirStream) {
                    deleteFile(p);
                }
            }
        }
    }

    private void deleteDir(@NonNull String stickerPackId) throws IOException {
        Path dir = Paths.get(internalStoragePath, stickerPackId);
        assert Files.isDirectory(dir);
        Files.deleteIfExists(dir);
    }

    private void deleteFile(@NonNull Path path) throws IOException {
        deleteIfNotDir(path);
    }

    private void deleteIfNotDir(@NonNull Path path) throws IOException {
        if (!Files.isDirectory(path)) {
            Files.deleteIfExists(path);
        }
    }

}
