/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.dao;

import android.content.Context;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import com.noptokai.stickers.entity.StickerPacks;
import com.noptokai.stickers.wa.StickerPack;

import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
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

    public static StickerPackDao instance;

    public static final String WEBP = ".webp";
    public static final String PNG = ".png";
    private static final String CONTENT_FILE = "/pack_data";
    private final Path contentFilePath;


    public static StickerPackDao getInstance(final Context context){
        if(instance == null){
            instance = new StickerPackDao(context);
        }
        return instance;
    }

    private StickerPackDao(final Context context){
        this.contentFilePath = Paths.get(context.getFilesDir().getPath(), CONTENT_FILE);
        initContentFile();
    }

    public StickerPacks getAll() {
        StickerPacks stickerPacks;
        try (ObjectInputStream objectInputStream = new ObjectInputStream(Files.newInputStream(contentFilePath))) {
            stickerPacks = (StickerPacks) objectInputStream.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("getAll error:  " + e.getMessage(), e);
        }
        stickerPacks.getStickerPackList().forEach(this::validateStickerPack);
        return stickerPacks;
    }


    public void insert(StickerPack newStickerPack) {
        StickerPacks stickerPacks = getAll();
        validateStickerPack(newStickerPack);
        stickerPacks.getStickerPackList().add(newStickerPack);
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(Files.newOutputStream(contentFilePath))) {
            objectOutputStream.writeObject(stickerPacks);
        } catch (IOException e) {
            throw new RuntimeException("insert error: " + e.getMessage(), e);
        }
    }

    public int update(StickerPack updatedStickerPack) {
        int rowsAffected = 0;
        StickerPacks stickerPacks = getAll();
        validateStickerPack(updatedStickerPack);
        Optional<StickerPack> optionalStickerPack = stickerPacks.getStickerPackList().stream().filter(stickerPack -> stickerPack.getIdentifier().equals(updatedStickerPack.getIdentifier())).findFirst();
        if(optionalStickerPack.isPresent()){
            try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(Files.newOutputStream(contentFilePath))) {
                updateStickerPack(optionalStickerPack.get(), updatedStickerPack);
                objectOutputStream.writeObject(stickerPacks);
                rowsAffected = 1;
            } catch (IOException e) {
                throw new RuntimeException("update error: " + e.getMessage(), e);
            }
        }
        return rowsAffected;
    }

    public int delete(@NonNull String identifier) {
        int rowsAffected = 0;
        if(!identifier.isEmpty()){
            StickerPacks stickerPacks = getAll();
            stickerPacks.getStickerPackList().removeIf(stickerPack -> stickerPack.getIdentifier().equals(identifier));
            try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(Files.newOutputStream(contentFilePath))) {
                objectOutputStream.writeObject(stickerPacks);
                rowsAffected = 1;
            } catch (IOException e) {
                Log.e(getClass().getCanonicalName(), "IOException when deleting pack:" + identifier, e);
            }
        }
        return rowsAffected;
    }

    public List<File> fetchStickersForPack(String identifier){
        List<File> stickers = new ArrayList<>();
        if(!identifier.isBlank()){
            File stickerPackDir = new File(contentFilePath + "/" + identifier);
            if(stickerPackDir.exists()){
                stickers.addAll(Arrays.stream(Objects.requireNonNull(
                        stickerPackDir.listFiles((file, fileName) -> fileName.endsWith(WEBP))))
                    .collect(Collectors.toList()));
            }
        }
        return stickers;
    }

    public File fetchSticker(@NonNull String fileName, @NonNull String identifier){
        File sticker = null;
        if(!identifier.isBlank()){
            File stickerPackDir = new File(contentFilePath + "/" + identifier);
            if(stickerPackDir.exists()){
                sticker = Arrays.stream(Objects.requireNonNull(
                        stickerPackDir.listFiles((file, s) -> s.equals(fileName))))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("error fetching sticker " + fileName));
            }
        }
        return sticker;
    }


    private void updateStickerPack(StickerPack currentStickerPack, StickerPack updatedStickerPack){
        validateStickerPack(updatedStickerPack);
        if(!currentStickerPack.getName().equals(updatedStickerPack.getName())){
            currentStickerPack.setName(updatedStickerPack.getName());
        }
        if(!currentStickerPack.getPublisher().equals(updatedStickerPack.getPublisher())){
            currentStickerPack.setPublisher(updatedStickerPack.getPublisher());
        }
        if(!currentStickerPack.getTrayImageFile().equals(updatedStickerPack.getTrayImageFile())){
            currentStickerPack.setTrayImageFile(updatedStickerPack.getTrayImageFile());
        }
        if(currentStickerPack.isAnimatedStickerPack() != updatedStickerPack.isAnimatedStickerPack()){
            currentStickerPack.setAnimatedStickerPack(updatedStickerPack.isAnimatedStickerPack());
        }
    }

    private void validateStickerPack(StickerPack stickerPack) {
        if (TextUtils.isEmpty(stickerPack.getIdentifier())) {
            throw new IllegalStateException("identifier cannot be empty");
        }
        if (TextUtils.isEmpty(stickerPack.getName())) {
            throw new IllegalStateException("name cannot be empty");
        }
        if (TextUtils.isEmpty(stickerPack.getPublisher())) {
            throw new IllegalStateException("publisher cannot be empty");
        }
        if (TextUtils.isEmpty(stickerPack.getTrayImageFile())) {
            throw new IllegalStateException("tray_image_file cannot be empty");
        }
        if (stickerPack.getStickers() == null || stickerPack.getStickers().isEmpty()) {
            throw new IllegalStateException("sticker list is empty");
        }
        if (stickerPack.getIdentifier().contains("..") || stickerPack.getIdentifier().contains("/")) {
            throw new IllegalStateException("identifier should not contain .. or / to prevent directory traversal");
        }
        stickerPack.getStickers().forEach(s -> validateSticker(s.getImageFileName()));
    }

    private void validateSticker(String imageFile) {
        if (imageFile == null || TextUtils.isEmpty(imageFile)) {
            throw new IllegalStateException("sticker image_file cannot be empty");
        }
        if (!imageFile.endsWith(WEBP)) {
            throw new IllegalStateException("image file for stickers should be webp files, image file is: " + imageFile);
        }
        if (imageFile.contains("..") || imageFile.contains("/")) {
            throw new IllegalStateException("the file name should not contain .. or / to prevent directory traversal, image file is:" + imageFile);
        }
    }


    private void initContentFile(){
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(Files.newOutputStream(contentFilePath, StandardOpenOption.CREATE))) {
            ArrayList<StickerPack> packList = new ArrayList<>();
            StickerPacks stickerPacks = new StickerPacks(packList);
            objectOutputStream.writeObject(stickerPacks);
        } catch (IOException e){
            if(!(e instanceof FileAlreadyExistsException)){
                Log.e(getClass().getCanonicalName(), "couldn't create ContentFile", e);
            }
        }
    }
}
