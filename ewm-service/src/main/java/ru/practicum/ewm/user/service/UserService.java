package ru.practicum.ewm.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.ewm.exception.ConflictException;
import ru.practicum.ewm.exception.NotFoundException;
import ru.practicum.ewm.user.dto.CreateUserRequest;
import ru.practicum.ewm.user.dto.UserDto;
import ru.practicum.ewm.user.mapper.UserMapper;
import ru.practicum.ewm.user.model.User;
import ru.practicum.ewm.user.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService implements UserServiceInterface {

	private final UserRepository userRepository;

	@Override
	public List<UserDto> getUsers(List<Long> ids, Integer from, Integer size) {
		List<User> users = ids == null || ids.isEmpty()
				? userRepository.findPage(from, size)
				: userRepository.findPageByIdIn(ids, from, size);
		return users.stream().map(UserMapper::toDto).toList();
	}

	@Override
	@Transactional
	public UserDto create(CreateUserRequest request) {
		if (userRepository.existsByEmail(request.getEmail())) {
			throw new ConflictException("Пользователь с email " + request.getEmail() + " уже существует");
		}
		User user = userRepository.save(UserMapper.toEntity(request));
		return UserMapper.toDto(user);
	}

	@Override
	@Transactional
	public void delete(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new NotFoundException("Пользователь с id=" + userId + " не найден"));
		userRepository.delete(user);
	}
}
