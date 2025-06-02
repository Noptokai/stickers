package com.noptokai.stickers.ui.viewmodel;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.viewmodel.CreationExtras;

import com.noptokai.stickers.StickerApp;
import com.noptokai.stickers.config.AppContainer;
import com.noptokai.stickers.provider.FileNameProvider;
import com.noptokai.stickers.usecase.StickerPackUseCase;

import io.reactivex.disposables.CompositeDisposable;
import lombok.Getter;
import lombok.NonNull;


@Getter
public abstract class BaseViewModel extends AndroidViewModel {


    private final CompositeDisposable disposables;


    BaseViewModel(@NonNull CreationExtras creationExtras) {
        super(getApplicationExtra(creationExtras));
        disposables = new CompositeDisposable();
    }

    private static StickerApp getApplicationExtra(@NonNull CreationExtras creationExtras) {
        return (StickerApp) creationExtras.get(ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }

    StickerPackUseCase stickerPackUseCase() {
        return appContainer().stickerPackUseCase();
    }

    FileNameProvider fileNameProvider() {
        return appContainer().fileNameProvider();
    }

    private AppContainer appContainer(){
        return ((StickerApp) getApplication()).appContainer();
    }

}
