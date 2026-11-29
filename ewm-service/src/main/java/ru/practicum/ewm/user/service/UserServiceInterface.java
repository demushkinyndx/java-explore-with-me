package ru.practicum.ewm.user.service;

import ru.practicum.ewm.user.dto.CreateUserRequest;
import ru.practicum.ewm.user.dto.UserDto;

import java.util.List;

public interface UserServiceInterface {

	List<UserDto> getUsers(List<Long> ids, Integer from, Integer size);

	UserDto create(CreateUserRequest request);

	void delete(Long userId);
}
