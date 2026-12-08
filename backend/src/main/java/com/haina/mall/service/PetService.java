package com.haina.mall.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.haina.mall.config.BusinessException;
import com.haina.mall.mapper.PetMapper;
import com.haina.mall.mapper.PetVaccineMapper;
import com.haina.mall.mapper.ReminderMapper;
import com.haina.mall.mapper.UserMapper;
import com.haina.mall.model.Pet;
import com.haina.mall.model.PetVaccine;
import com.haina.mall.model.Reminder;
import com.haina.mall.model.User;
import com.haina.mall.util.UserUtil;
import com.haina.mall.vo.PetVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class PetService {

    private final PetMapper petMapper;
    private final PetVaccineMapper vaccineMapper;
    private final ReminderMapper reminderMapper;
    private final UserMapper userMapper;
    private final JavaMailSender mailSender;

    // ---------------- 宠物档案 ----------------

    public List<PetVo> list() {
        int userId = UserUtil.getCurrentUserId();
        LambdaQueryWrapper<Pet> q = new LambdaQueryWrapper<>();
        q.eq(Pet::getUserId, userId).orderByDesc(Pet::getId);
        List<PetVo> result = new ArrayList<>();
        for (Pet p : petMapper.selectList(q)) {
            result.add(toVo(p, vaccinesOf(p.getId())));
        }
        return result;
    }

    public PetVo detail(int id) {
        Pet p = owned(id);
        return toVo(p, vaccinesOf(id));
    }

    public PetVo save(Pet pet) {
        pet.setUserId(UserUtil.getCurrentUserId());
        pet.setId(null);
        if (pet.getSpecies() == null) pet.setSpecies("猫");
        petMapper.insert(pet);
        return toVo(pet, List.of());
    }

    public PetVo update(int id, Pet form) {
        Pet p = owned(id);
        form.setId(id);
        form.setUserId(p.getUserId());
        petMapper.updateById(form);
        return toVo(petMapper.selectById(id), vaccinesOf(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(int id) {
        owned(id);
        LambdaQueryWrapper<PetVaccine> vq = new LambdaQueryWrapper<>();
        vq.eq(PetVaccine::getPetId, id);
        vaccineMapper.delete(vq);

        LambdaQueryWrapper<Reminder> rq = new LambdaQueryWrapper<>();
        rq.eq(Reminder::getPetId, id);
        reminderMapper.delete(rq);

        petMapper.deleteById(id);
    }

    // ---------------- 疫苗记录 ----------------

    public List<PetVaccine> vaccines(int petId) {
        owned(petId);
        return vaccinesOf(petId);
    }

    public PetVaccine addVaccine(int petId, PetVaccine v) {
        owned(petId);
        v.setId(null);
        v.setPetId(petId);
        if (v.getType() == null) v.setType("疫苗");
        vaccineMapper.insert(v);
        return v;
    }

    public void deleteVaccine(int vaccineId) {
        PetVaccine v = vaccineMapper.selectById(vaccineId);
        if (v == null) throw new BusinessException("记录不存在");
        owned(v.getPetId());
        vaccineMapper.deleteById(vaccineId);
    }

    // ---------------- 提醒 ----------------

    public List<Reminder> reminders() {
        int userId = UserUtil.getCurrentUserId();
        LambdaQueryWrapper<Reminder> q = new LambdaQueryWrapper<>();
        q.eq(Reminder::getUserId, userId).orderByAsc(Reminder::getStatus)
                .orderByDesc(Reminder::getRemindDate).orderByDesc(Reminder::getId);
        return reminderMapper.selectList(q);
    }

    public long unreadCount() {
        int userId = UserUtil.getCurrentUserId();
        LambdaQueryWrapper<Reminder> q = new LambdaQueryWrapper<>();
        q.eq(Reminder::getUserId, userId).eq(Reminder::getStatus, 0);
        return reminderMapper.selectCount(q);
    }

    public void read(int id) {
        Reminder r = reminderMapper.selectById(id);
        if (r == null || !r.getUserId().equals(UserUtil.getCurrentUserId())) {
            throw new BusinessException("提醒不存在");
        }
        r.setStatus(1);
        reminderMapper.updateById(r);
    }

    public void readAll() {
        int userId = UserUtil.getCurrentUserId();
        LambdaQueryWrapper<Reminder> q = new LambdaQueryWrapper<>();
        q.eq(Reminder::getUserId, userId).eq(Reminder::getStatus, 0);
        Reminder update = new Reminder();
        update.setStatus(1);
        reminderMapper.update(update, q);
    }

    /**
     * 扫描 7 天内到期的疫苗/驱虫记录，生成站内提醒并发邮件。
     * 由 ReminderTask 每日 09:00 调用；也可在启动时手动调一次。
     */
    @Transactional(rollbackFor = Exception.class)
    public int generateReminders() {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<PetVaccine> q = new LambdaQueryWrapper<>();
        q.isNotNull(PetVaccine::getNextDate)
                .between(PetVaccine::getNextDate, today, today.plusDays(7));
        List<PetVaccine> due = vaccineMapper.selectList(q);

        int created = 0;
        for (PetVaccine v : due) {
            Pet pet = petMapper.selectById(v.getPetId());
            if (pet == null) continue;

            LambdaQueryWrapper<Reminder> exist = new LambdaQueryWrapper<>();
            exist.eq(Reminder::getPetId, v.getPetId())
                    .eq(Reminder::getType, v.getType())
                    .eq(Reminder::getRemindDate, v.getNextDate())
                    .eq(Reminder::getTitle, pet.getName() + "的" + v.getName());
            if (reminderMapper.selectCount(exist) > 0) continue;

            Reminder r = new Reminder();
            r.setUserId(pet.getUserId());
            r.setPetId(pet.getId());
            r.setType(v.getType());
            r.setTitle(pet.getName() + "的" + v.getName());
            r.setContent(pet.getName() + " 的" + v.getType() + "将于 " + v.getNextDate() + " 到期，记得提前预约");
            r.setRemindDate(v.getNextDate());
            r.setStatus(0);
            r.setChannel("site");
            reminderMapper.insert(r);
            created++;
            sendMail(pet, v);
        }
        log.info("疫苗提醒扫描完成，新增 {} 条", created);
        return created;
    }

    private void sendMail(Pet pet, PetVaccine v) {
        try {
            User user = userMapper.selectById(pet.getUserId());
            if (user == null || user.getEmail() == null || user.getEmail().isBlank()) return;
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setSubject("毛球日记 · " + pet.getName() + " 的" + v.getType() + "要到期啦");
            mail.setFrom("1446532033@qq.com");
            mail.setTo(user.getEmail());
            mail.setText("主人你好：\n\n" + pet.getName() + " 的「" + v.getName() + "」将在 "
                    + v.getNextDate() + " 到期，请提前预约，别忘了带上疫苗本。\n\n—— 毛球日记");
            mailSender.send(mail);
        } catch (Exception e) {
            log.warn("提醒邮件发送失败：{}", e.getMessage());
        }
    }

    // ---------------- 内部工具 ----------------

    private Pet owned(int id) {
        Pet p = petMapper.selectById(id);
        if (p == null || !p.getUserId().equals(UserUtil.getCurrentUserId())) {
            throw new BusinessException("宠物不存在");
        }
        return p;
    }

    private List<PetVaccine> vaccinesOf(int petId) {
        LambdaQueryWrapper<PetVaccine> q = new LambdaQueryWrapper<>();
        q.eq(PetVaccine::getPetId, petId).orderByDesc(PetVaccine::getDoneDate);
        return vaccineMapper.selectList(q);
    }

    public PetVo toVo(Pet p, List<PetVaccine> vaccines) {
        PetVo vo = new PetVo();
        BeanUtils.copyProperties(p, vo);
        vo.setVaccines(vaccines);
        vo.setVaccineCount(vaccines.size());

        if (p.getBirthday() != null) {
            Period period = Period.between(p.getBirthday(), LocalDate.now());
            int months = period.getYears() * 12 + period.getMonths();
            months = Math.max(months, 0);
            vo.setAgeMonth(months);
            vo.setLifeStage(months < 12 ? "幼年" : months <= 96 ? "成年" : "老年");
        } else {
            vo.setLifeStage("未知");
        }

        LocalDate today = LocalDate.now();
        vaccines.stream()
                .filter(v -> v.getNextDate() != null && !v.getNextDate().isBefore(today))
                .min((a, b) -> a.getNextDate().compareTo(b.getNextDate()))
                .ifPresent(v -> {
                    vo.setNextDate(v.getNextDate());
                    vo.setNextType(v.getType());
                });
        return vo;
    }
}
