package school.faang.user_service.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import school.faang.user_service.client.DiceBearClient;
import school.faang.user_service.dto.UserDto;
import school.faang.user_service.dto.UserDtoForUpdate;
import school.faang.user_service.entity.user.Country;
import school.faang.user_service.entity.user.User;
import school.faang.user_service.entity.user.UserProfilePic;
import school.faang.user_service.exception.CountryNotFoundException;
import school.faang.user_service.mapper.UserMapper;
import school.faang.user_service.repository.user.CountryRepository;
import school.faang.user_service.service.S3Service;
import school.faang.user_service.service.UserRepositoryService;
import school.faang.user_service.service.UserService;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepositoryService userRepositoryService;
    private final CountryRepository countryRepository;
    private final UserMapper userMapper;
    private final S3Service s3Service;
    private final DiceBearClient diceBearClient;

    @Value("${minio.bucket}")
    private String bucket;

    @Override
    public UserDto createUser(UserDto userDto) {
        Country country = findById(userDto.getCountryId());

        User user = userMapper.mapToUser(userDto);
        user.setActive(true);
        user = userRepositoryService.save(user);

        user = createUserAvatar(user);
        user = userRepositoryService.save(user);

        country.getResidents().add(user);
        countryRepository.save(country);

        log.info("Пользователь успешно создан. ID пользователя: {}, имя: {}", user.getId(), user.getUsername());

        userDto = userMapper.mapToUserDto(user);

        return userDto;
    }

    @Override
    public UserDto updateUser(UserDtoForUpdate userDtoForUpdate, long userId) {
        User user = userRepositoryService.findById(userId);

        Long oldCountryId = null;
        if (userDtoForUpdate.getCountryId() != null) {
            oldCountryId = user.getCountry().getId();
            Country oldCountry = findById(oldCountryId);

            List<User> residents = oldCountry.getResidents();
            residents.remove(user);
            oldCountry.setResidents(residents);
            countryRepository.save(oldCountry);

            user.setCountry(findById(userDtoForUpdate.getCountryId()));
        }

        userMapper.updatedUser(userDtoForUpdate, user);
        user = userRepositoryService.save(user);
        log.info("Пользователь успешно обновлён. ID пользователя: {}, имя: {}", user.getId(), user.getUsername());

        if (oldCountryId != null) {
            Country newCountry = findById(userDtoForUpdate.getCountryId());
            List<User> newResidents = newCountry.getResidents();
            newResidents.add(user);
            newCountry.setResidents(newResidents);
            countryRepository.save(newCountry);
        }

        return userMapper.mapToUserDto(user);
    }

    @Override
    public UserDto deleteUser(long userId) {
        User user = userRepositoryService.findById(userId);
        userRepositoryService.delete(user);

        Country country = findById(user.getCountry().getId());
        country.getResidents().remove(user);
        countryRepository.save(country);
        log.info("Пользователь успешно удалён. ID пользователя: {}, имя: {}", user.getId(), user.getUsername());

        return userMapper.mapToUserDto(user);
    }

    @Override
    public UserDto getUser(long userId) {
        User user = userRepositoryService.findById(userId);
        return userMapper.mapToUserDto(user);
    }

    @Override
    public byte[] getAvatarByUserId(long userId){
        User user = userRepositoryService.findById(userId);
        UserProfilePic userProfilePic = user.getUserProfilePic();

        if (userProfilePic == null){
            user = createUserAvatar(user);
        }

        return s3Service.getFile(bucket, user.getUserProfilePic().getFileId());
    }

    private User createUserAvatar(User user){
        String key = String.valueOf(user.getUsername() + user.getId());
        String bigFile = diceBearClient.getUserAvatar(key, 1.0);

        user.setUserProfilePic(UserProfilePic.builder()
                .fileId(key)
                .build());
        s3Service.uploadFile(bigFile, bucket, key);
        user = userRepositoryService.save(user);

        log.info("Аватар пользователя успешно создан! ID пользователя: {}, Ключ аватара: {}", user.getId(), key);

        return user;
    }

    private Country findById(long id) {
        return countryRepository.findById(id).orElseThrow(
                () -> new CountryNotFoundException("Страна (ID: %s) не найдена".formatted(id)));
    }
}
