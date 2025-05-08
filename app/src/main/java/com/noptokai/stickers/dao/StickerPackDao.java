/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.dao;

import static android.content.ContentResolver.SCHEME_ANDROID_RESOURCE;
import static com.noptokai.stickers.util.Constants.DEFAULT_TRAY_IMAGE_FILENAME;
import static com.noptokai.stickers.util.Constants.WEBP_EXTENSION;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import com.noptokai.stickers.R;
import com.noptokai.stickers.entity.NewStickerPack;
import com.noptokai.stickers.entity.StickerPack;
import com.noptokai.stickers.entity.StickerPacks;
import com.noptokai.stickers.util.Util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;


/*
 TODO: Currently using file storage for convenience. Replace with room implementation
 */
public class StickerPackDao {


    private static final String LAST_ID_FILE = "/last_id";
    private static final String CONTENT_FILE = "/pack_data";

    private final String internalStoragePath;
    private final Path contentFilePath;
    private final Path lastIdFilePath;
    private final ContentResolver contentResolver;

    private StickerPacks cachedStickerPacks;


    public StickerPackDao(@NonNull Context context) {
        this.contentResolver = context.getContentResolver();
        this.internalStoragePath = context.getFilesDir().getPath();
        this.lastIdFilePath = Paths.get(context.getFilesDir().getPath(), LAST_ID_FILE);
        this.contentFilePath = Paths.get(context.getFilesDir().getPath(), CONTENT_FILE);
    }

    public StickerPacks getAll() throws IOException {
        return cachedStickerPacks != null ? cachedStickerPacks : readStickerPacks();
    }

    public Uri getImageUri(@NonNull final String identifier, @NonNull String fileName) {
        return Uri.fromFile(new File(Paths.get(internalStoragePath, identifier, fileName).toString()));
    }

    public StickerPack insert(@NonNull StickerPack stickerPack) throws IOException {
        StickerPack insertedStickerPack;
        StickerPacks stickerPacks = getAll();
        stickerPacks.getStickerPackList().add(stickerPack);
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(Files.newOutputStream(contentFilePath))) {
            objectOutputStream.writeObject(stickerPacks);
            updateLastId(stickerPack.getIdentifier());
            insertedStickerPack = stickerPack;
        }
        cache(stickerPacks);
        return insertedStickerPack;
    }

    public int update(@NonNull StickerPack updatedStickerPack) throws IOException {
        int rowsAffected = 0;
        StickerPacks stickerPacks = getAll();
        Optional<StickerPack> optionalStickerPack = stickerPacks.getStickerPackList().stream()
                .filter(stickerPack -> stickerPack.getIdentifier().equals(updatedStickerPack.getIdentifier()))
                .findFirst();
        if (optionalStickerPack.isPresent()) {
            try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(Files.newOutputStream(contentFilePath))) {
                updateStickerPack(optionalStickerPack.get(), updatedStickerPack);
                objectOutputStream.writeObject(stickerPacks);
                rowsAffected = 1;
            }
            cache(stickerPacks);
        }
        return rowsAffected;
    }

    public int delete(@NonNull final String identifier) throws IOException {
        int rowsAffected = 0;
        if (!identifier.isEmpty()) {
            StickerPacks stickerPacks = getAll();
            boolean removed = stickerPacks.getStickerPackList().removeIf(stickerPack -> stickerPack.getIdentifier().equals(identifier));
            if (removed) {
                try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(Files.newOutputStream(contentFilePath))) {
                    objectOutputStream.writeObject(stickerPacks);
                }
                rowsAffected = 1;
                cache(stickerPacks);
            }
        }
        return rowsAffected;
    }

    public String nextId() throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(lastIdFilePath)) {
            long lastId = Long.parseLong(reader.readLine());
            return String.valueOf(lastId + 1);
        }
    }

    public void rollbackInsert(@NonNull final String identifier, int rollbackStepCount) throws IOException {
        if (!TextUtils.isEmpty(identifier) && rollbackStepCount > 0) {
            Path stickerPackDir = Paths.get(internalStoragePath, identifier);
            if (rollbackStepCount == 3) {
                delete(identifier);
            }
            if (rollbackStepCount >= 2) {
                deleteDirContents(stickerPackDir, identifier);
            }
            deleteDir(stickerPackDir, identifier);
        }
    }

    public List<File> fetchStickersForPack(@NonNull final String identifier) {
        List<File> stickers = new ArrayList<>();
        if (!identifier.isBlank()) {
            File stickerPackDir = new File(internalStoragePath + "/" + identifier);
            if (stickerPackDir.exists()) {
                stickers.addAll(Arrays.stream(Objects.requireNonNull(
                                stickerPackDir.listFiles((file, fileName) -> fileName.endsWith(WEBP_EXTENSION))))
                        .collect(Collectors.toList()));
            }
        }
        return stickers;
    }

    public File fetchSticker(@NonNull String fileName, @NonNull final String identifier) {
        File sticker = null;
        if (!identifier.isBlank()) {
            File stickerPackDir = new File(internalStoragePath + "/" + identifier);
            if (stickerPackDir.exists()) {
                sticker = Arrays.stream(Objects.requireNonNull(
                                stickerPackDir.listFiles((file, s) -> s.equals(fileName))))
                        .findFirst()
                        .orElse(null);
            }
        }
        return sticker;
    }

    public void saveTrayImageFile(@NonNull Context context, @NonNull Uri uri, @NonNull final String identifier) throws IOException {
        if (SCHEME_ANDROID_RESOURCE.equals(uri.getScheme())) {
            saveImageFile(context, identifier);
        } else {
            saveImageFile(uri, identifier);
        }
    }

    public int saveStickerImageFiles(@NonNull List<Uri> uriList, @NonNull final String identifier) {
        int countSuccess = uriList.size();
        for (Uri uri : uriList) {
            try {
                saveImageFile(uri, identifier);
            } catch (IOException e) {
                countSuccess -= 1;
            }
        }
        return countSuccess;
    }

    public void deleteStickerPackAssets(@NonNull final String identifier) throws IOException {
        final Path stickerPackDir = Paths.get(internalStoragePath, identifier);
        deleteDirContents(stickerPackDir, identifier);
        deleteDir(stickerPackDir, identifier);
    }

    public void initStickerPackDirectory(@NonNull final String identifier) throws IOException {
        Path path = Paths.get(internalStoragePath, identifier);
        try {
            Files.createDirectory(path);
        } catch (FileAlreadyExistsException e) {
            Log.d(getClass().getSimpleName(), "Dir contents:");
            try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(path)) {
                dirStream.forEach(p -> Log.d(getClass().getSimpleName(), p.toString()));
            }
            throw new IOException(e);
        }

    }

    public void initStorageFiles() throws IOException {
        if (Files.exists(contentFilePath) || Files.exists(lastIdFilePath)) {
            throw new IllegalStateException("Storage files already exist");
        }
        initContentFile();
        initLastIdFile();
    }

    private StickerPacks readStickerPacks() throws IOException {
        try (ObjectInputStream objectInputStream = new ObjectInputStream(Files.newInputStream(contentFilePath))) {
            StickerPacks stickerPacks = (StickerPacks) objectInputStream.readObject();
            cache(stickerPacks);
            return cachedStickerPacks;
        } catch (ClassNotFoundException e) {
            throw new IOException(e);
        }
    }

    private void saveImageFile(Uri uri, @NonNull final String identifier) throws IOException {
        String fileName = Util.getFileName(contentResolver, uri);
        Path newFilePath = Paths.get(internalStoragePath, identifier, fileName);
        Files.copy(contentResolver.openInputStream(uri), newFilePath);
    }

    private void saveImageFile(Context context, @NonNull final String identifier) throws IOException {
        Path newFilePath = Paths.get(internalStoragePath, identifier, DEFAULT_TRAY_IMAGE_FILENAME);
        try (InputStream is = context.getResources().openRawResource(R.raw.default_tray_image)) {
            Files.copy(is, newFilePath);
        }
    }

    private void updateStickerPack(StickerPack currentStickerPack, StickerPack updatedStickerPack) {
        if (!currentStickerPack.getName().equals(updatedStickerPack.getName())) {
            currentStickerPack.setName(updatedStickerPack.getName());
        }
        if (!currentStickerPack.getPublisher().equals(updatedStickerPack.getPublisher())) {
            currentStickerPack.setPublisher(updatedStickerPack.getPublisher());
        }
        if (!currentStickerPack.getTrayImageFile().equals(updatedStickerPack.getTrayImageFile())) {
            currentStickerPack.setTrayImageFile(updatedStickerPack.getTrayImageFile());
        }
        if (currentStickerPack.isAnimatedStickerPack() != updatedStickerPack.isAnimatedStickerPack()) {
            currentStickerPack.setAnimatedStickerPack(updatedStickerPack.isAnimatedStickerPack());
        }
    }

    private void cache(StickerPacks stickerPacks) {
        if (stickerPacks != null) {
            cachedStickerPacks = stickerPacks;
        }
    }

    private void deleteDirContents(Path dir, @NonNull final String identifier) throws IOException {
        try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(dir)) {
            dirStream.forEach(p -> {
                try {
                    if (!Files.deleteIfExists(p)) {
                        logE("Can not delete file " + identifier + "/" + p.getFileName() + " because it doesn't exist", null);
                    }
                } catch (IOException e) {
                    logE("Can not delete file " + identifier + "/" + p.getFileName(), e);
                }
            });
        }
    }

    private void deleteDir(Path dir, @NonNull final String identifier) throws IOException {
        if (!Files.deleteIfExists(dir)) {
            logE("Can not delete directory with identifier=" + identifier + " because it doesn't exist", null);
        }
    }

    private void updateLastId(@NonNull final String id) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(lastIdFilePath)) {
            writer.write(id);
        }
    }

    private void renameFilesIfAlreadyExist(@NonNull final String identifier, NewStickerPack newStickerPack) {
        updateFileNameIfExists(Util.getFileName(contentResolver, newStickerPack.getTrayIconImageUri()), identifier);
        newStickerPack.getStickerUris().forEach(uri -> updateFileNameIfExists(Util.getFileName(contentResolver, uri), identifier));
    }

    private String updateFileNameIfExists(String fileName, @NonNull final String identifier) {
        File currentFile = new File(internalStoragePath + "/" + identifier + "/" + fileName);
        if (currentFile.exists()) {
            final String regex = "\\.";
            return fileName.split(regex)[0] + System.currentTimeMillis() + fileName.split(regex)[1];
        }
        return fileName;
    }

    private void initContentFile() throws IOException {
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(Files.newOutputStream(contentFilePath))) {
            objectOutputStream.writeObject(new StickerPacks());
        }
    }

    private void initLastIdFile() throws IOException {
        try (BufferedWriter bufferedWriter = Files.newBufferedWriter(lastIdFilePath)) {
            bufferedWriter.write("0");
            bufferedWriter.flush();
        }
    }

    private static void logE(String msg, Throwable e) {
        Log.e(StickerPackDao.class.getSimpleName(), msg, e);
    }
}
