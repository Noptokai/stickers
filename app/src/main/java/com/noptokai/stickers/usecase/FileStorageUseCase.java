package com.noptokai.stickers.usecase;

import static com.noptokai.stickers.util.Constants.PNG_EXTENSION;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.noptokai.stickers.R;
import com.noptokai.stickers.ui.fragment.StickerPackCardFragment;
import com.noptokai.stickers.ui.viewmodel.uistate.ImageUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

import io.reactivex.Completable;


public class FileStorageUseCase implements IFileStorageUseCase {


    private static final String TAG = "FileStorageUseCase";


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
    public Completable saveTrayImage(@NonNull TrayImageUiState trayImage, @NonNull String stickerPackId) {
        return Completable.fromAction(() -> createStickerPackDirIfNotExists(stickerPackId))
                .andThen(saveImageFile(trayImage, stickerPackId));
    }

    @Override
    public Completable saveSticker(@NonNull List<StickerUiState> stickers, @NonNull String stickerPackId) {
        Completable currentCompletable = Completable.fromAction(() -> createStickerPackDirIfNotExists(stickerPackId));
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

    @Override
    public Completable deleteStickers(List<StickerUiState> stickers, String identifier) {
        return Completable.fromAction(() -> {
            if (stickers != null) {
                deleteFiles(stickers.stream()
                        .map(sticker -> Paths.get(internalStoragePath, identifier, sticker.getFileName()))
                        .collect(Collectors.toList())
                );
            }
        });
    }

    @Override
    public Completable deleteTrayImage(String identifier) {
        return Completable.fromAction(() -> {
            if (!TextUtils.isEmpty(identifier)) {
                Path path = Paths.get(internalStoragePath, identifier);
                try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(path, getTrayImageDirStreamFilter())) {
                    Iterator<Path> iterator = dirStream.iterator();
                    if (iterator.hasNext()) {
                        deleteFile(iterator.next());
                    }
                }
            }
        });
    }

    private void createStickerPackDirIfNotExists(@NonNull String stickerPackId) throws IOException {
        Path stickerPackDir = Paths.get(internalStoragePath, stickerPackId);
        if (!Files.isDirectory(stickerPackDir)) {
            Files.createDirectory(stickerPackDir);
        }
    }

    private Completable saveImageFile(@NonNull ImageUiState image, @NonNull String stickerPackId) {
        Path path = Paths.get(internalStoragePath, stickerPackId, image.getFileName());
        return Completable.fromAction(() -> saveFile(path, image.getContent()));
    }

    private void saveFile(Path path, byte[] content) throws IOException {
        try (OutputStream os = Files.newOutputStream(path)) {
            Log.d(TAG, "Saving image " + path);
            os.write(content);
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
        Log.d(TAG, "Deleting dir " + dir);
        Files.deleteIfExists(dir);
    }

    private void deleteFiles(@NonNull List<Path> paths) throws IOException {
        for (Path path : paths) {
            deleteIfNotDir(path);
        }
    }

    private void deleteFile(@NonNull Path path) throws IOException {
        deleteIfNotDir(path);
    }

    private void deleteIfNotDir(@NonNull Path path) throws IOException {
        if (!Files.isDirectory(path)) {
            Log.d(TAG, "Deleting file " + path);
            Files.deleteIfExists(path);
        }
    }

    private DirectoryStream.Filter<Path> getTrayImageDirStreamFilter() {
        return entry -> entry.endsWith(PNG_EXTENSION);
    }

}
