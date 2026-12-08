package com.haina.mall.controller;

import com.haina.mall.model.Reminder;
import com.haina.mall.service.PetService;
import com.haina.mall.vo.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 站内提醒
 */
@RestController
@RequestMapping("reminders")
@RequiredArgsConstructor
public class ReminderController {

    private final PetService petService;

    @GetMapping
    public R<List<Reminder>> list() {
        return R.ok(petService.reminders());
    }

    @GetMapping("unread-count")
    public R<Long> unreadCount() {
        return R.ok(petService.unreadCount());
    }

    @PutMapping("{id}/read")
    public R<Void> read(@PathVariable("id") int id) {
        petService.read(id);
        return R.ok();
    }

    @PutMapping("read-all")
    public R<Void> readAll() {
        petService.readAll();
        return R.ok();
    }
}
