package com.group4.ecommerceplatform.services.client;

import com.group4.ecommerceplatform.dto.PasswordChangeDto;
import com.group4.ecommerceplatform.dto.ProfileUpdateDto;
import com.group4.ecommerceplatform.entities.User;

public interface AccountService {

    User getProfile(Integer userId);

    User updateProfile(Integer userId, ProfileUpdateDto dto);

    void changePassword(Integer userId, PasswordChangeDto dto);
}
