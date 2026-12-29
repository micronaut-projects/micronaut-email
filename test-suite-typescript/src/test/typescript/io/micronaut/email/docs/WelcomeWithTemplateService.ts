import { BodyType, Email, EmailSender, MultipartBody } from "java:io.micronaut.email";
import { TemplateBody } from "java:io.micronaut.email.template";
import { ModelAndView } from "java:io.micronaut.views";
import { Singleton } from "java:jakarta.inject";

@Singleton
export class WelcomeWithTemplateService {

    constructor(private readonly emailSender: EmailSender<unknown, unknown>) {
    }

    sendWelcomeEmail(): void {
        const model = {
            message: "Hello dear Micronaut user",
            copyright: "© 2021 MICRONAUT FOUNDATION. ALL RIGHTS RESERVED",
            address: "12140 Woodcrest Executive Dr., Ste 300 St. Louis, MO 63141"
        };
        this.emailSender.send(Email.builder()
            .from("sender@example.com")
            .to("john@example.com")
            .subject("Micronaut test")
            .body(new MultipartBody(
                new TemplateBody(BodyType.HTML, new ModelAndView("htmltemplate", model)),
                new TemplateBody(BodyType.TEXT, new ModelAndView("texttemplate", model)))));
    }
}
