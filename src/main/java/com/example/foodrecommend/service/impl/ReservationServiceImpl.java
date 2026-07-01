package com.example.foodrecommend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.foodrecommend.dao.ReservationMapper;
import com.example.foodrecommend.entity.Reservation;
import com.example.foodrecommend.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReservationServiceImpl implements ReservationService {

    @Autowired
    private ReservationMapper reservationMapper;

    @Override
    public Reservation create(Long userId, Long restaurantId, String reserveDate, String reserveTime,
                              Integer peopleCount, String contactName, String contactPhone, String remark) {
        Reservation reservation = new Reservation();
        reservation.setReserveNo("RES" + System.currentTimeMillis() + (int)(Math.random() * 1000));
        reservation.setUserId(userId);
        reservation.setRestaurantId(restaurantId);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        reservation.setReserveDate(LocalDate.parse(reserveDate, formatter).atStartOfDay());
        reservation.setReserveTime(reserveTime);
        reservation.setPeopleCount(peopleCount);
        reservation.setContactName(contactName);
        reservation.setContactPhone(contactPhone);
        reservation.setRemark(remark);
        reservation.setStatus(1);
        reservation.setCreateTime(LocalDateTime.now());
        reservation.setUpdateTime(LocalDateTime.now());
        reservationMapper.insert(reservation);
        return reservation;
    }

    @Override
    public List<Reservation> findByUserId(Long userId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getUserId, userId);
        wrapper.orderByDesc(Reservation::getCreateTime);
        return reservationMapper.selectList(wrapper);
    }

    @Override
    public List<Reservation> findByRestaurantId(Long restaurantId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getRestaurantId, restaurantId);
        wrapper.orderByDesc(Reservation::getCreateTime);
        return reservationMapper.selectList(wrapper);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        Reservation reservation = reservationMapper.selectById(id);
        if (reservation != null) {
            reservation.setStatus(status);
            reservation.setUpdateTime(LocalDateTime.now());
            reservationMapper.updateById(reservation);
        }
    }

    @Override
    public Reservation findById(Long id) {
        return reservationMapper.selectById(id);
    }
}