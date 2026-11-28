package ru.mirea.visitpass.android.net;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;
import ru.mirea.visitpass.android.model.AnalyticsResponse;
import ru.mirea.visitpass.android.model.AuditEventDto;
import ru.mirea.visitpass.android.model.BulkRequest;
import ru.mirea.visitpass.android.model.BulkResponse;
import ru.mirea.visitpass.android.model.ChangePasswordRequest;
import ru.mirea.visitpass.android.model.CreateRequestDto;
import ru.mirea.visitpass.android.model.CreateUserDto;
import ru.mirea.visitpass.android.model.CreateUserResponse;
import ru.mirea.visitpass.android.model.EmployeeDto;
import ru.mirea.visitpass.android.model.EmployeeResponse;
import ru.mirea.visitpass.android.model.ImportApply;
import ru.mirea.visitpass.android.model.ImportPreview;
import ru.mirea.visitpass.android.model.LoginRequest;
import ru.mirea.visitpass.android.model.LoginResponse;
import ru.mirea.visitpass.android.model.NoteDto;
import ru.mirea.visitpass.android.model.NoteResponse;
import ru.mirea.visitpass.android.model.Page;
import ru.mirea.visitpass.android.model.RefreshRequest;
import ru.mirea.visitpass.android.model.RequestResponse;
import ru.mirea.visitpass.android.model.ResetPasswordResponse;
import ru.mirea.visitpass.android.model.TokenResponse;
import ru.mirea.visitpass.android.model.UpdateRequestDto;
import ru.mirea.visitpass.android.model.UpdateUserDto;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.model.UserResponse;

public interface VisitPassApi {

    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest body);

    @POST("auth/refresh")
    Call<TokenResponse> refresh(@Body RefreshRequest body);

    @POST("auth/logout")
    Call<Void> logout(@Body RefreshRequest body);

    @GET("auth/me")
    Call<UserDto> me();

    @POST("auth/change-password")
    Call<Void> changePassword(@Body ChangePasswordRequest body);

    @GET("requests")
    Call<Page<RequestResponse>> listRequests(
            @Query("q") String q,
            @Query("employeeId") String employeeId,
            @Query("status") String status,
            @Query("escort") Boolean escort,
            @Query("risk") String risk,
            @Query("tag") String tag,
            @Query("archived") String archived,
            @Query("minGuests") Integer minGuests,
            @Query("maxGuests") Integer maxGuests,
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort,
            @Query("dir") String dir);

    @GET("requests/{id}")
    Call<RequestResponse> getRequest(@Path("id") String id);

    @POST("requests")
    Call<RequestResponse> createRequest(@Body CreateRequestDto body);

    @PUT("requests/{id}")
    Call<RequestResponse> updateRequest(
            @Path("id") String id, @Body UpdateRequestDto body);

    @DELETE("requests/{id}")
    Call<RequestResponse> archiveRequest(@Path("id") String id);

    @POST("requests/{id}/restore")
    Call<RequestResponse> restoreRequest(@Path("id") String id);

    @DELETE("requests/{id}/permanent")
    Call<Map<String, String>> deleteRequestPermanent(@Path("id") String id);

    @GET("requests/{id}/notes")
    Call<List<NoteResponse>> listNotes(@Path("id") String id);

    @POST("requests/{id}/notes")
    Call<NoteResponse> createNote(
            @Path("id") String id, @Body NoteDto body);

    @PUT("requests/notes/{noteId}")
    Call<NoteResponse> updateNote(
            @Path("noteId") String noteId, @Body NoteDto body);

    @DELETE("requests/notes/{noteId}")
    Call<Void> deleteNote(@Path("noteId") String noteId);

    @POST("requests/bulk")
    Call<BulkResponse> bulk(@Body BulkRequest body);

    @GET("employees")
    Call<List<EmployeeResponse>> listEmployees(
            @Query("active") Boolean active);

    @GET("employees/{id}")
    Call<EmployeeResponse> getEmployee(@Path("id") String id);

    @POST("employees")
    Call<EmployeeResponse> createEmployee(@Body EmployeeDto body);

    @PUT("employees/{id}")
    Call<EmployeeResponse> updateEmployee(
            @Path("id") String id, @Body EmployeeDto body);

    @POST("employees/{id}/enable")
    Call<EmployeeResponse> enableEmployee(@Path("id") String id);

    @POST("employees/{id}/disable")
    Call<EmployeeResponse> disableEmployee(@Path("id") String id);

    @GET("analytics/summary")
    Call<AnalyticsResponse> analyticsSummary();

    @Streaming
    @GET("requests/export")
    Call<ResponseBody> exportRequests(
            @Query("q") String q,
            @Query("employeeId") String employeeId,
            @Query("status") String status,
            @Query("escort") Boolean escort,
            @Query("risk") String risk,
            @Query("tag") String tag,
            @Query("archived") String archived,
            @Query("minGuests") Integer minGuests,
            @Query("maxGuests") Integer maxGuests);

    @Multipart
    @POST("requests/import/preview")
    Call<ImportPreview> importPreview(@Part MultipartBody.Part file);

    @Multipart
    @POST("requests/import/apply")
    Call<ImportApply> importApply(
            @Part MultipartBody.Part file,
            @Query("mode") String mode);

    @GET("admin/users")
    Call<Page<UserResponse>> listUsers(
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort);

    @POST("admin/users")
    Call<CreateUserResponse> createUser(@Body CreateUserDto body);

    @PUT("admin/users/{id}")
    Call<UserResponse> updateUser(
            @Path("id") String id, @Body UpdateUserDto body);

    @POST("admin/users/{id}/reset-password")
    Call<ResetPasswordResponse> resetPassword(@Path("id") String id);

    @GET("admin/audit")
    Call<Page<AuditEventDto>> audit(
            @Query("q") String q,
            @Query("eventType") String eventType,
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort,
            @Query("dir") String dir);
}
