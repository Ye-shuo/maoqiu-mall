package com.haina.mall.controller;

import com.haina.mall.model.Pet;
import com.haina.mall.model.PetVaccine;
import com.haina.mall.model.Reminder;
import com.haina.mall.service.PetService;
import com.haina.mall.vo.PetVo;
import com.haina.mall.vo.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 宠物档案 / 疫苗记录
 */
@RestController
@RequestMapping("pets")
@RequiredArgsConstructor
public class PetController {

    private final PetService petService;

    @GetMapping
    public R<List<PetVo>> list() {
        return R.ok(petService.list());
    }

    @GetMapping("{id}")
    public R<PetVo> detail(@PathVariable("id") int id) {
        return R.ok(petService.detail(id));
    }

    @PostMapping
    public R<PetVo> save(@RequestBody Pet pet) {
        return R.ok(petService.save(pet));
    }

    @PutMapping("{id}")
    public R<PetVo> update(@PathVariable("id") int id, @RequestBody Pet pet) {
        return R.ok(petService.update(id, pet));
    }

    @DeleteMapping("{id}")
    public R<Void> delete(@PathVariable("id") int id) {
        petService.delete(id);
        return R.ok();
    }

    @GetMapping("{id}/vaccines")
    public R<List<PetVaccine>> vaccines(@PathVariable("id") int id) {
        return R.ok(petService.vaccines(id));
    }

    @PostMapping("{id}/vaccines")
    public R<PetVaccine> addVaccine(@PathVariable("id") int id, @RequestBody PetVaccine vaccine) {
        return R.ok(petService.addVaccine(id, vaccine));
    }

    @DeleteMapping("vaccines/{id}")
    public R<Void> deleteVaccine(@PathVariable("id") int id) {
        petService.deleteVaccine(id);
        return R.ok();
    }
}
