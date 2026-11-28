package school.faang.user_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "diceBear", url = "${dice-bear.url}")
public interface DiceBearClient {

    @GetMapping(
            value = "/10.x/notionists/svg",
            produces = "image/svg+xml"
    )
    String getUserAvatar(
            @RequestParam("seed") String seed,
            @RequestParam(value = "scale", required = false) Double scale);
}
