package com.noptokai.stickers.usecase;

import static com.noptokai.stickers.domain.StickerOperation.ADD;
import static com.noptokai.stickers.domain.StickerOperation.REMOVE;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.noptokai.stickers.dao.IStickerPackDao;
import com.noptokai.stickers.domain.StickerOperation;
import com.noptokai.stickers.domain.entity.Sticker;
import com.noptokai.stickers.domain.entity.StickerPack;
import com.noptokai.stickers.domain.entity.StickerPackWithStickers;
import com.noptokai.stickers.ui.viewmodel.uistate.ImageUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;
import com.noptokai.stickers.util.Mapper;
import com.noptokai.stickers.util.StickerPackValidator;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import io.reactivex.Completable;
import io.reactivex.Flowable;
import io.reactivex.Single;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class StickerPackUseCase implements IStickerPackUseCase {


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
        StickerPack stickerPackEntity = mapper.toEntityIgnoreStickers(stickerPack);
        return dao.insert(stickerPackEntity)
                .flatMap(id -> insertStickers(
                        stickerPack.getStickers(),
                        id))
                .flatMap(this::saveAssets);
    }

    @Override
    public Single<StickerPackUiState> updateStickerPack(
            @NonNull StickerPackUiState stickerPack,
            boolean updatedStickerPack,
            boolean updatedTrayImage,
            Map<StickerUiState, StickerOperation> stickersChangeRegistry) {

        validator.validateUpdate(stickerPack, updatedTrayImage, updatedStickers(stickersChangeRegistry));
        String stickerPackId = stickerPack.getIdentifier();
        List<StickerUiState> removedStickers = getStickersToUpdate(stickersChangeRegistry, REMOVE);
        List<StickerUiState> addedStickers = getStickersToUpdate(stickersChangeRegistry, ADD);

        return deleteRemovedStickers(removedStickers, stickerPackId)
                .andThen(deleteOldTrayImageIfUpdated(updatedTrayImage, stickerPackId))
                .andThen(moveTempFilesAndUpdateUris(addedStickers, stickerPack.getTrayImage(), stickerPackId))
                .andThen(insertStickers(addedStickers, Long.parseLong(stickerPackId))).ignoreElement()
                .andThen(updateStickerPack(stickerPack, updatedStickerPack || updatedTrayImage))
                .andThen(fileStorageUseCase.deleteTempDir(stickerPackId))
                .andThen(dao.getStickerPackById(Long.parseLong(stickerPackId)))
                .map(mapper::toUiState);
    }

    @Override
    public Completable deleteStickerPack(@NonNull StickerPackUiState stickerPack) {
        StickerPackWithStickers stickerPackEntity = mapper.toEntity(stickerPack);
        return fileStorageUseCase.deleteStickerPackAssets(stickerPack.getIdentifier())
                .andThen(dao.deleteStickerPackAndStickers(stickerPackEntity.getStickerPack(), stickerPackEntity.getStickers()));
    }

    @Override
    public Flowable<StickerUiState> saveTempStickers(List<StickerUiState> stickers, String stickerPackId) {
        return Flowable.fromIterable(stickers)
                .flatMap(sticker -> {
                    String uniqueFileName = fileStorageUseCase.getUpdatedFileNameIfExists(sticker.getFileName(), stickerPackId, true);
                    return fileStorageUseCase.saveTempImage(uniqueFileName, stickerPackId, sticker.getContent())
                            .map(path -> updateImage(sticker, path, true))
                            .toFlowable();
                });
    }

    @Override
    public Completable removeTempStickers(List<StickerUiState> stickers, String stickerPackId) {
        return Flowable.fromIterable(stickers)
                .flatMapCompletable(sticker ->
                        fileStorageUseCase.deleteFile(sticker.getFileName(), stickerPackId, true)
                );
    }

    @Override
    public Single<TrayImageUiState> saveTempTrayImage(TrayImageUiState trayImage, String stickerPackId) throws IOException {
        return fileStorageUseCase.deleteTrayImageIfExists(stickerPackId, true)
                .andThen(fileStorageUseCase.saveTempImage(trayImage.getFileName(), stickerPackId, trayImage.getContent()))
                .map(path -> updateImage(trayImage, path, true));
    }

    @Override
    public Completable deleteTempDir(String stickerPackId) {
        return fileStorageUseCase.deleteTempDir(stickerPackId);
    }

    private <T extends ImageUiState> T updateImage(T image, Path path, boolean temp) {
        image.setFileName(path.getFileName().toString());
        image.setUri(Uri.fromFile(path.toFile().getAbsoluteFile()));
        image.setTemp(temp);
        return image;
    }

    private Single<Long> saveAssets(long stickerPackId) {
        String identifier = String.valueOf(stickerPackId);
        return fileStorageUseCase.renameNewStickerPackDir(identifier).toSingleDefault(stickerPackId);
    }

    private Single<Long> insertStickers(List<StickerUiState> addedStickers, long stickerPackId) {
        List<Sticker> stickerEntities = mapper.toEntityStickerList(addedStickers, stickerPackId);
        return dao.insertStickers(stickerEntities).toSingleDefault(stickerPackId);
    }

    private Completable deleteRemovedStickers(List<StickerUiState> stickers, String stickerPackId) {
        if (stickers == null) {
            return Completable.complete();
        }
        return dao.deleteStickers(mapper.toEntityStickerList(stickers, Long.parseLong(stickerPackId)))
                .andThen(deleteStickerAssets(stickers, stickerPackId));
    }

    private Completable deleteStickerAssets(List<StickerUiState> stickers, String stickerPackId) {
        if (stickers == null) {
            return Completable.complete();
        }
        return Flowable.fromIterable(stickers)
                .flatMapCompletable(sticker ->
                        fileStorageUseCase.deleteFile(sticker.getFileName(), stickerPackId, false));
    }

    private Completable deleteOldTrayImageIfUpdated(boolean updatedTrayImage, String stickerPackId) {
        if (!updatedTrayImage) {
            return Completable.complete();
        }
        return Completable.fromCallable(() -> fileStorageUseCase.deleteTrayImageIfExists(stickerPackId, false));
    }

    private Completable updateStickerPack(StickerPackUiState stickerPack, boolean updatedStickerPack) {
        if (!updatedStickerPack) {
            return Completable.complete();
        }
        return dao.updateStickerPack(mapper.toEntityIgnoreStickers(stickerPack));
    }

    private Completable moveTempFilesAndUpdateUris(@NonNull List<StickerUiState> addedStickers, @NonNull TrayImageUiState trayImage, @NonNull String stickerPackId) {
        List<ImageUiState> imagesToMove = new ArrayList<>(addedStickers);
        if (trayImage.isTemp()) {
            imagesToMove.add(trayImage);
        }
        return Flowable.fromIterable(imagesToMove)
                .flatMapSingle(image ->
                        fileStorageUseCase.moveTempFile(image.getFileName(), stickerPackId)
                                .map(newPath -> updateImage(image, newPath, false))
                ).ignoreElements();
    }

    private List<StickerUiState> getStickersToUpdate(Map<StickerUiState, StickerOperation> stickersChangeRegistry, StickerOperation op) {
        if (!updatedStickers(stickersChangeRegistry)) {
            return new ArrayList<>();
        }
        return stickersChangeRegistry.entrySet().stream()
                .filter(entry -> op == entry.getValue())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private boolean updatedStickers(Map<StickerUiState, StickerOperation> stickersChangeRegistry) {
        return !stickersChangeRegistry.isEmpty();
    }

}
