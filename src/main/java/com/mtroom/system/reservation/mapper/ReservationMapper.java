package com.mtroom.system.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mtroom.system.reservation.entity.Reservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {

    @Select("""
            SELECT COUNT(1)
            FROM reservation r
            WHERE r.room_id = #{roomId}
              AND r.booking_date = #{bookingDate}
              AND r.status IN ('PENDING','APPROVED')
              AND NOT (#{endTime} <= r.start_time OR #{startTime} >= r.end_time)
            """)
    Integer countConflict(Long roomId, String bookingDate, String startTime, String endTime);
}
