package com.noptokai.stickers.ui.viewmodel;

import static com.noptokai.stickers.ui.fragment.StickerPackCardFragment.DEFAULT_TRAY_IMAGE_URI;
import static com.noptokai.stickers.util.Constants.DEFAULT_TRAY_IMAGE_FILENAME;

import android.net.Uri;
import android.util.Log;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.viewmodel.CreationExtras;

import com.noptokai.stickers.R;
import com.noptokai.stickers.ui.image.ImageFormat;
import com.noptokai.stickers.ui.image.ImageResizer;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerPackUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.StickerUiState;
import com.noptokai.stickers.ui.viewmodel.uistate.TrayImageUiState;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import lombok.Getter;
import lombok.NonNull;

@Getter
public abstract class StickerPackViewModel extends BaseViewModel implements ImageResizer {

    /**
     * Do not change below values of below 3 lines as this is also used by WhatsApp
     */
    public static final String EXTRA_STICKER_PACK_ID = "sticker_pack_id";
    public static final String EXTRA_STICKER_PACK_AUTHORITY = "sticker_pack_authority";
    public static final String EXTRA_STICKER_PACK_NAME = "sticker_pack_name";

    public static final String EXTRA_STICKER_PACK = "sticker_pack";
    public static final String EXTRA_IMAGE = "image";

    public static final String EXTRA_STICKER_PACK_PUBLISHER = "sticker_pack_publisher";
    public static final String EXTRA_STICKER_PACK_TRAY_IMAGE_URI = "sticker_pack_tray_image_uri";
    public static final String EXTRA_STICKER_PACK_STICKERS_URIS = "sticker_pack_stickers_uris";
    public static final String EXTRA_STICKER_PACK_ANIMATION = "sticker_pack_animation";
    public static final String EXTRA_STICKER_PACK_WEBSITE = "sticker_pack_website";
    public static final String EXTRA_STICKER_PACK_EMAIL = "sticker_pack_email";
    public static final String EXTRA_STICKER_PACK_PRIVACY_POLICY = "sticker_pack_privacy_policy";
    public static final String EXTRA_STICKER_PACK_LICENSE_AGREEMENT = "sticker_pack_license_agreement";

    private final StickerPackUiState stickerPack;

    private final MutableLiveData<StickerUiState> savedTempSticker;
    private final MutableLiveData<TrayImageUiState> savedTempTrayImage;


    StickerPackViewModel(CreationExtras creationExtras, @NonNull StickerPackUiState stickerPack) {
        super(creationExtras);
        this.stickerPack = stickerPack;
        this.savedTempSticker = new MutableLiveData<>();
        this.savedTempTrayImage = new MutableLiveData<>();
    }

    private static boolean isDefaultTrayImage(Uri uri) {
        return DEFAULT_TRAY_IMAGE_URI.equals(uri);
    }

    public MutableLiveData<StickerUiState> savedTempSticker() {
        return savedTempSticker;
    }

    public MutableLiveData<TrayImageUiState> savedTempTrayImage() {
        return savedTempTrayImage;
    }

    public void saveTempStickerFiles(List<Uri> uris) {
        List<StickerUiState> stickers = toStickers(uris);
        getDisposables().add(
                stickerPackUseCase().saveTempStickers(stickers, getStickerPack().getIdentifier())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeOn(Schedulers.io())
                        .subscribe(
                                savedTempSticker::setValue,
                                e -> savedTempSticker.setValue(null))
        );
    }

    public void removeTempStickers(List<StickerUiState> stickers) {
        getDisposables().add(
                stickerPackUseCase().removeTempStickers(stickers, getStickerPack().getIdentifier())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeOn(Schedulers.io())
                        .doOnError(e -> Log.d(getClass().getSimpleName(), "Error removing temp stickers: " + e.getMessage()))
                        .subscribe());
    }

    public void saveTempTrayImage(Uri uri) throws IOException {
        getDisposables().add(
                stickerPackUseCase().saveTempTrayImage(toTrayImage(uri), getStickerPack().getIdentifier())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeOn(Schedulers.io())
                        .doOnSuccess(savedTempTrayImage::setValue)
                        .doOnError(e -> savedTempTrayImage.setValue(null))
                        .subscribe()
        );
    }

    public void deleteTempDir() {
        getDisposables().add(
                stickerPackUseCase().deleteTempDir(getStickerPack().getIdentifier())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribeOn(Schedulers.io())
                        .doOnError(e -> Log.d(getClass().getSimpleName(), "Error deleting temp dir: " + e.getMessage()))
                        .subscribe()
        );
    }

    public abstract void setName(String name);

    public abstract void setPublisher(String publisher);

    public abstract void setTrayImage(TrayImageUiState trayImage);

    public abstract List<StickerUiState> getStickers();

    public abstract List<Uri> getStickerUris();

    public abstract void addSticker(StickerUiState sticker);

    public abstract void removeStickers(List<StickerUiState> stickers);

    public abstract void setIsAnimated(boolean isAnimated);

    public abstract boolean hasStickerPackChanged();

    TrayImageUiState toTrayImage(Uri uri) {
        return new TrayImageUiState(
                getTrayImageFileName(uri),
                uri,
                isDefaultTrayImage(uri),
                getTrayImageBytesResized(uri)
        );
    }

    List<StickerUiState> toStickers(List<Uri> uris) {
        return uris.stream().map(this::toSticker).collect(Collectors.toList());
    }

    private byte[] getTrayImageBytesResized(Uri uri) {
        if (isDefaultTrayImage(uri)) {
            return getRawResourceBytes(getApplication().getResources(), R.raw.default_tray_image);
        }
        return resize(getApplication().getContentResolver(), uri, ImageFormat.PNG);
    }

    private StickerUiState toSticker(Uri uri) {
        return new StickerUiState(
                0,
                getFileName(uri),
                uri,
                resize(getApplication().getContentResolver(), uri, ImageFormat.WEBP)
        );
    }

    private String getTrayImageFileName(Uri uri) {
        String fileName = DEFAULT_TRAY_IMAGE_FILENAME;
        if (!StickerPackViewModel.isDefaultTrayImage(uri)) {
            fileName = getFileName(uri);
        }
        return fileName;
    }

    private String getFileName(Uri uri) {
        return getFileName(getApplication().getContentResolver(), uri);
    }

}
