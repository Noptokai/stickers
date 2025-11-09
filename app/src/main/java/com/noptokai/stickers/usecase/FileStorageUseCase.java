package com.noptokai.stickers.usecase;

import static com.noptokai.stickers.util.Constants.EXTENSION_PNG;
import static com.noptokai.stickers.util.Constants.EXTENSION_WEBP;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Objects;
import java.util.regex.Pattern;

import io.reactivex.Completable;
import io.reactivex.Single;


public class FileStorageUseCase implements IFileStorageUseCase {


    private static final String TAG = "FileStorageUseCase";
    private static final String FIRST_COPY_SUFFIX = " (1)";
    private static final String DOT_STR = ".";
    private static final String LEFT_PARENTHESIS = "(";
    private static final String RIGHT_PARENTHESIS = ")";
    private static final String FILE_COPY_COUNT_REGEX = ".*\\([0-9]{1,2}\\)$";
    public static final String TEMP_DIR = "temp";
    public static final String NEW_STICKER_PACK_DIR = "?";


    private final String internalStoragePath;


    public FileStorageUseCase(@NonNull Context context) {
        this.internalStoragePath = context.getFilesDir().getPath();
    }

    @Override
    @Nullable
    public File getFile(@NonNull String fileName, @NonNull String stickerPackId) {
        Path path = getFilePath(fileName, stickerPackId);
        if (Files.exists(path) && !Files.isDirectory(path)) {
            return path.toFile();
        }
        return null;
    }

    @Override
    public Single<Path> saveTempImage(@NonNull String fileName, String stickerPackId, byte[] content) {
        Path dest = getTempFilePath(fileName, stickerPackId);
        return createStickerPackFileSystemIfNotExists(stickerPackId)
                .andThen(Completable.fromAction(() -> saveFile(dest, content)))
                .toSingleDefault(dest);
    }

    @Override
    public Completable deleteFile(@NonNull String fileName, String stickerPackId, boolean temp) throws IOException {
        Path path = temp ? getTempFilePath(fileName, stickerPackId) : getFilePath(fileName, stickerPackId);
        assert !Files.isDirectory(path);
        boolean deleted = Files.deleteIfExists(path);
        Log.d(TAG, (deleted ? "Deleted file: " : "Could not delete file ") + path);
        return Completable.complete();
    }

    @Override
    public Completable deleteTrayImageIfExists(String identifier, boolean temp) throws IOException {
        Path path = temp ? getTempDir(identifier) : getStickerPackDir(identifier);
        if (Files.exists(path)) {
            try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(path, getTrayImageDirStreamFilter())) {
                Iterator<Path> iterator = dirStream.iterator();
                if (iterator.hasNext()) {
                    return deleteFile(iterator.next().getFileName().toString(), identifier, temp);
                }
            }
        }
        return Completable.complete();
    }

    @Override
    public Completable deleteStickerPackAssets(@NonNull String stickerPackId) {
        Completable deleteDirContents = Completable.fromAction(() -> deleteDirContents(stickerPackId, false));
        Completable deleteDir = Completable.fromAction(() -> deleteDir(stickerPackId, false));
        return deleteDirContents.andThen(deleteDir);
    }

    @Override
    public Completable renameNewStickerPackDir(@NonNull String stickerPackId) {
        Path source = Paths.get(internalStoragePath, NEW_STICKER_PACK_DIR);
        Path target = getStickerPackDir(stickerPackId);
        return Completable.fromAction(() -> moveFile(source, target));
    }

    @Override
    public Single<Path> moveTempFile(@NonNull String fileName, @NonNull String stickerPackId) {
        return Single.fromCallable(() -> {
            Path tempFile = getTempFilePath(fileName, stickerPackId);
            String uniqueFileName = getUpdatedFileNameIfExists(fileName, stickerPackId, false);
            Path targetFile = Paths.get(getStickerPackDir(stickerPackId).toString(), uniqueFileName);
            moveFile(tempFile, targetFile);
            return targetFile;
        });
    }

    @Override
    public Completable deleteTempDir(String stickerPackId) {
        Completable deleteDirContents = Completable.fromAction(() -> deleteDirContents(stickerPackId, true));
        Completable deleteDir = Completable.fromAction(() -> deleteDir(stickerPackId, true));
        return deleteDirContents.andThen(deleteDir);
    }

    @Override
    public String getUpdatedFileNameIfExists(@NonNull String fileName, String stickerPackId, boolean temp) {
        while (fileNameExists(fileName, stickerPackId, temp)) {
            fileName = initOrIncreaseCounterInName(fileName);
        }
        return fileName;
    }

    private Completable createStickerPackFileSystemIfNotExists(String stickerPackId) {
        Completable createStickerPackDir = Completable.fromAction(() -> createStickerPackDirIfNotExists(stickerPackId));
        Completable createTempDir = Completable.fromAction(() -> createStickerPackTempDirIfNotExists(stickerPackId));
        return createStickerPackDir.andThen(createTempDir);
    }

    private void createStickerPackDirIfNotExists(String stickerPackId) throws IOException {
        Path stickerPackDir = getStickerPackDir(stickerPackId);
        if (!Files.isDirectory(stickerPackDir)) {
            Files.createDirectory(stickerPackDir);
            Log.d(TAG, "Created sticker pack dir: " + stickerPackDir);
        }
    }

    private void createStickerPackTempDirIfNotExists(String stickerPackId) throws IOException {
        if (stickerPackId != null) {
            Path stickerPackDir = getTempDir(stickerPackId);
            if (!Files.isDirectory(stickerPackDir)) {
                Files.createDirectory(stickerPackDir);
                Log.d(TAG, "Created sticker pack temp dir: " + stickerPackDir);
            }
        }
    }

    private String initOrIncreaseCounterInName(String fileName) {
        int extensionIndex = fileName.lastIndexOf(DOT_STR);
        String extension = fileName.substring(extensionIndex);
        assert extension.equals(EXTENSION_PNG) || extension.equals(EXTENSION_WEBP);
        String rawFileName = fileName.substring(0, extensionIndex);
        Pattern countRegex = Pattern.compile(FILE_COPY_COUNT_REGEX);
        if (!Pattern.matches(countRegex.pattern(), rawFileName)) {
            return rawFileName + FIRST_COPY_SUFFIX + extension;
        }
        int nextCopyNumber = Integer.parseInt(getCopyCounter(rawFileName)) + 1;
        return getFileNameWithoutCopyCounter(rawFileName) + LEFT_PARENTHESIS + nextCopyNumber + RIGHT_PARENTHESIS + extension;
    }

    @NonNull
    private static String getCopyCounter(String rawFileName) {
        return rawFileName.substring(rawFileName.length() - 2, rawFileName.length() - 1);
    }

    @NonNull
    private static String getFileNameWithoutCopyCounter(String rawFileName) {
        return rawFileName.substring(0, rawFileName.length() - 3);
    }

    private void saveFile(Path path, byte[] content) throws IOException {
        try (OutputStream os = Files.newOutputStream(path)) {
            os.write(content);
            Log.d(TAG, "Saved image " + path);
        }
    }

    private void moveFile(Path source, Path target) throws IOException {
        Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        Log.d(TAG, "Moved file " + source + " to " + target);
    }

    private void deleteDirContents(String stickerPackId, boolean temp) throws IOException {
        Path dir = temp ? getTempDir(stickerPackId) : getStickerPackDir(stickerPackId);
        if (Files.isDirectory(dir)) {
            Log.d(TAG, "Deleting contents from: " + dir);
            try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(dir)) {
                for (Path p : dirStream) {
                    deleteFile(p.getFileName().toString(), stickerPackId, temp);
                }
            }
        }
    }

    private void deleteDir(String stickerPackId, boolean temp) throws IOException {
        Path dir = temp ? getTempDir(stickerPackId) : getStickerPackDir(stickerPackId);
        if (Files.isDirectory(dir)) {
            Files.delete(dir);
            Log.d(TAG, "Deleted directory " + dir);
        }
    }

    private DirectoryStream.Filter<Path> getTrayImageDirStreamFilter() {
        return entry -> entry.getFileName().toString().toLowerCase().endsWith(EXTENSION_PNG);
    }

    private boolean fileNameExists(@NonNull String fileName, String stickerPackId, boolean temp) {
        if (temp) {
            return Files.exists(getTempFilePath(fileName, stickerPackId));
        } else {
            return Files.exists(getFilePath(fileName, stickerPackId));
        }
    }

    private Path getTempDir(String stickerPackId) {
        if (stickerPackId == null) {
            return Paths.get(internalStoragePath, NEW_STICKER_PACK_DIR);
        } else {
            return Paths.get(internalStoragePath, stickerPackId, TEMP_DIR);
        }
    }

    private Path getTempFilePath(String fileName, String stickerPackId) {
        if (stickerPackId == null) {
            return Paths.get(internalStoragePath, NEW_STICKER_PACK_DIR, fileName);
        } else {
            return Paths.get(internalStoragePath, stickerPackId, TEMP_DIR, fileName);
        }
    }

    private Path getFilePath(String fileName, String stickerPackId) {
        return Paths.get(internalStoragePath, stickerPackId, fileName);
    }

    private Path getStickerPackDir(String stickerPackId) {
        return Paths.get(internalStoragePath, Objects.requireNonNullElse(stickerPackId, NEW_STICKER_PACK_DIR));
    }

}
