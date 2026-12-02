package ru.mirea.visitpass.android.net;

import android.app.Activity;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.util.Ui;

public abstract class UiCallback<T> implements Callback<T> {

    private final Activity activity;

    protected UiCallback(Activity activity) {
        this.activity = activity;
    }

    protected abstract void onOk(T body);

    protected void onApiError(ApiError error) {
        Ui.showError(activity, error);
    }

    protected void onNetworkError(Throwable t) {
        Ui.toast(activity, "Нет соединения с сервером");
    }

    @Override
    public final void onResponse(Call<T> call, Response<T> response) {
        if (Ui.dead(activity)) {
            return;
        }
        if (!response.isSuccessful() || response.body() == null) {
            onApiError(ErrorParser.parse(response));
            return;
        }
        onOk(response.body());
    }

    @Override
    public final void onFailure(Call<T> call, Throwable t) {
        if (Ui.dead(activity)) {
            return;
        }
        onNetworkError(t);
    }
}
