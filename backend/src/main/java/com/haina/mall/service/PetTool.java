package com.haina.mall.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.haina.mall.mapper.PetMapper;
import com.haina.mall.mapper.PetVaccineMapper;
import com.haina.mall.mapper.ProductMapper;
import com.haina.mall.model.Pet;
import com.haina.mall.model.PetVaccine;
import com.haina.mall.model.Product;
import org.springframework.ai.tool.annotation.Tool;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

/**
 * 给 AI 喂养顾问用的工具集。
 * 注意：不是 Spring Bean —— 每次请求 new 一个，把 userId 显式传进来。
 * 原因：AI 流式响应会在 Reactor 线程上执行工具调用，Sa-Token 的请求上下文可能丢失，
 * 直接调用 StpUtil 会抛 NotLoginException。
 */
public class PetTool {

    private final PetMapper petMapper;
    private final PetVaccineMapper vaccineMapper;
    private final ProductMapper productMapper;
    private final int userId;

    public PetTool(PetMapper petMapper, PetVaccineMapper vaccineMapper,
                   ProductMapper productMapper, int userId) {
        this.petMapper = petMapper;
        this.vaccineMapper = vaccineMapper;
        this.productMapper = productMapper;
        this.userId = userId;
    }

    @Tool(description = "查询当前用户全部宠物档案，返回名字、种类、品种、月龄、体重、是否绝育")
    public List<String> myPets() {
        LambdaQueryWrapper<Pet> q = new LambdaQueryWrapper<>();
        q.eq(Pet::getUserId, userId).orderByDesc(Pet::getId);
        List<Pet> pets = petMapper.selectList(q);
        List<String> result = new ArrayList<>();
        for (Pet p : pets) {
            String age = "未知";
            if (p.getBirthday() != null) {
                Period period = Period.between(p.getBirthday(), LocalDate.now());
                age = (period.getYears() * 12 + period.getMonths()) + "个月";
            }
            result.add(p.getName() + "｜" + p.getSpecies() + "｜" + (p.getBreed() == null ? "" : p.getBreed())
                    + "｜" + age + "｜" + (p.getWeight() == null ? "-" : p.getWeight() + "kg")
                    + "｜" + (p.getSterilized() != null && p.getSterilized() == 1 ? "已绝育" : "未绝育")
                    + (p.getRemark() == null || p.getRemark().isBlank() ? "" : "｜备注:" + p.getRemark()));
        }
        return result;
    }

    @Tool(description = "查询当前用户宠物的疫苗/驱虫到期情况，返回项目名称和到期日")
    public List<String> vaccineDue() {
        LambdaQueryWrapper<Pet> q = new LambdaQueryWrapper<>();
        q.eq(Pet::getUserId, userId);
        List<Pet> pets = petMapper.selectList(q);
        List<String> result = new ArrayList<>();
        for (Pet p : pets) {
            LambdaQueryWrapper<PetVaccine> vq = new LambdaQueryWrapper<>();
            vq.eq(PetVaccine::getPetId, p.getId())
                    .isNotNull(PetVaccine::getNextDate)
                    .ge(PetVaccine::getNextDate, LocalDate.now().minusMonths(1))
                    .orderByAsc(PetVaccine::getNextDate);
            for (PetVaccine v : vaccineMapper.selectList(vq)) {
                result.add(p.getName() + "｜" + v.getType() + "｜" + v.getName() + "｜到期:" + v.getNextDate());
            }
        }
        return result;
    }

    @Tool(description = "根据宠物种类(犬/猫/通用)和生命阶段(幼年/成年/老年)推荐在售商品，最多5条；参数不确定时传空字符串")
    public List<String> recommend(String petType, String lifeStage) {
        LambdaQueryWrapper<Product> q = new LambdaQueryWrapper<>();
        q.eq(Product::getStatus, 1);
        if (petType != null && !petType.isBlank()) q.eq(Product::getPetType, petType);
        if (lifeStage != null && !lifeStage.isBlank()) q.eq(Product::getLifeStage, lifeStage);
        q.orderByDesc(Product::getSales);
        q.last("limit 5");
        List<String> result = new ArrayList<>();
        for (Product p : productMapper.selectList(q)) {
            result.add(p.getName() + "｜¥" + p.getPrice() + "｜适用:" + p.getPetType() + "/" + p.getLifeStage()
                    + "｜库存:" + p.getStock());
        }
        if (result.isEmpty()) {
            result.add("当前没有匹配的在售商品，可以建议用户放宽筛选条件");
        }
        return result;
    }
}
