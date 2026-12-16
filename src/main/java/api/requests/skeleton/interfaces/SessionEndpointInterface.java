package api.requests.skeleton.interfaces;

// Сессия: у неё нет uuid, есть только «текущая сессия».
public interface SessionEndpointInterface {
    Object get();

    Object delete();
}
