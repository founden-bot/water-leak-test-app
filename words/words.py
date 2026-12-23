"""Every word of the app, in English and Spanish, once. `python3 words/words.py` writes Android's strings.xml files and the iPhone's
Localizable.strings files. An argument is written {1}, {2}; every argument is handed over as text."""
import os, re, sys

W = {
# key: (English, Spanish)
"app_name": ("Leak Detector", "Detector de fugas"),
"tab_check": ("Check", "Revisar"),
"tab_results": ("Results", "Resultados"),
"tab_fix": ("Get it fixed", "Reparar"),
"back": ("Back", "Atrás"),
"about": ("About this app", "Acerca de esta app"),
"done": ("Done", "Listo"),
"cancel": ("Cancel", "Cancelar"),
"next": ("Next", "Siguiente"),
"yes": ("Yes", "Sí"),
"no": ("No", "No"),
# Check
"home_title": ("Is there a water leak?", "¿Hay una fuga de agua?"),
"home_lede": ("Your water meter sees the leak you can't. Two readings with the water off tell you if there is one, and how big it is.",
              "Tu medidor de agua ve la fuga que tú no ves. Dos lecturas con el agua cerrada te dicen si hay una y de qué tamaño es."),
"meter_name": ("Water meter test", "Prueba del medidor"),
"meter_body": ("Finds a hidden leak anywhere in the home.", "Encuentra una fuga escondida en cualquier parte de la casa."),
"meter_start": ("Start the test", "Empezar la prueba"),
"meter_open": ("Open the running test", "Ver la prueba en marcha"),
"meter_left": ("{1} left", "Faltan {1}"),
"meter_due": ("Time for the second reading", "Es hora de la segunda lectura"),
"more_ways": ("Find where it is", "Encuentra dónde está"),
"toilet_name": ("Toilet test", "Prueba del inodoro"),
"toilet_body": ("Food coloring shows a leak you can't hear.", "El colorante muestra una fuga que no se oye."),
"drip_name": ("Dripping faucet", "Llave que gotea"),
"drip_body": ("Tap along with the drops, see the gallons.", "Toca con cada gota y mira los galones."),
"listen_name": ("Listen for the leak", "Escuchar la fuga"),
"listen_body": ("Compare the sound from spot to spot.", "Compara el sonido de un punto a otro."),
"where_name": ("Yard or house?", "¿Afuera o adentro?"),
"where_body": ("One valve tells you which side it is on.", "Una llave te dice de qué lado está."),
"now_name": ("Water coming out right now?", "¿Está saliendo agua ahora mismo?"),
"now_body": ("What to do first, in order.", "Qué hacer primero, en orden."),
# Meter test
"m1_title": ("Turn off everything that uses water", "Cierra todo lo que usa agua"),
"m1_a": ("Faucets, showers and garden hoses", "Llaves, regaderas y mangueras"),
"m1_b": ("Washing machine and dishwasher", "Lavadora y lavavajillas"),
"m1_c": ("Sprinklers and pool filler", "Aspersores y llenado de la piscina"),
"m1_d": ("Ice maker and water softener", "Máquina de hielo y suavizador de agua"),
"m1_e": ("Nobody flushes until the test is over", "Nadie usa el inodoro hasta terminar la prueba"),
"m1_button": ("Everything is off", "Todo está cerrado"),
"m2_title": ("Find your water meter", "Busca tu medidor de agua"),
"m2_body": ("Look for a box with a lid near the street or the sidewalk. In cold places the meter is often indoors, where the water pipe comes in. Lift the lid with care: spiders and snakes like it there.",
            "Busca una caja con tapa cerca de la calle o la acera. En lugares fríos el medidor suele estar adentro, donde entra la tubería de agua. Levanta la tapa con cuidado: ahí se meten arañas y culebras."),
"m2_dial": ("Many meters have a leak indicator: a small triangle, star or wheel that turns with the least flow. Is it moving?",
            "Muchos medidores tienen un indicador de fugas: un triángulo, estrella o ruedita que gira con el menor flujo. ¿Se mueve?"),
"m2_moving": ("It is moving", "Se mueve"),
"m2_still": ("It is still", "Está quieto"),
"m2_none": ("I don't see one", "No veo ninguno"),
"m2_moving_note": ("Then water is running somewhere. The readings will show how much.", "Entonces corre agua por alguna parte. Las lecturas mostrarán cuánta."),
"m2_still_note": ("A good sign. A very slow leak can still hide, so take the two readings.", "Buena señal. Una fuga muy lenta aún puede esconderse, así que toma las dos lecturas."),
"m2_none_note": ("No problem. The two readings do the work.", "No importa. Las dos lecturas hacen el trabajo."),
"m3_title": ("Type the first reading", "Escribe la primera lectura"),
"m3_body": ("Every digit from left to right, with the ones after the point.", "Todos los dígitos de izquierda a derecha, también los que van después del punto."),
"m3_field": ("First reading", "Primera lectura"),
"m3_unit": ("The meter counts in", "El medidor cuenta en"),
"unit_gal": ("Gallons", "Galones"),
"unit_cf": ("Cubic feet", "Pies cúbicos"),
"unit_ccf": ("CCF (100 cubic feet)", "CCF (100 pies cúbicos)"),
"m3_wait": ("Time between the readings", "Tiempo entre las lecturas"),
"t_30": ("30 minutes", "30 minutos"),
"t_60": ("1 hour", "1 hora"),
"t_120": ("2 hours", "2 horas"),
"m3_epa": ("The EPA tells homeowners to wait two hours. The longer the test, the smaller the leak it shows.",
           "La EPA recomienda esperar dos horas. Cuanto más larga la prueba, más pequeña la fuga que muestra."),
"m3_button": ("Start the clock", "Iniciar el reloj"),
"m3_error": ("Type the digits you see, for example 12345.67", "Escribe los dígitos que ves, por ejemplo 12345.67"),
"run_title": ("Use no water until the clock stops", "No uses agua hasta que pare el reloj"),
"run_first": ("First reading: {1}", "Primera lectura: {1}"),
"run_remind": ("Remind me when it is time", "Avísame cuando sea la hora"),
"run_reminded": ("You can close the app. It reminds you when it is time.", "Puedes cerrar la app. Te avisa cuando sea la hora."),
"run_due": ("Read the meter again", "Lee el medidor otra vez"),
"run_second": ("Second reading", "Segunda lectura"),
"run_result": ("See the result", "Ver el resultado"),
"run_early": ("You can also read it sooner: a shorter test shows only a bigger leak.", "También puedes leerlo antes: una prueba más corta solo muestra una fuga más grande."),
"run_stop": ("Stop this test", "Detener esta prueba"),
"run_stop_ask": ("Stop this test and forget the first reading?", "¿Detener esta prueba y olvidar la primera lectura?"),
"run_lower": ("This is lower than the first reading, {1}. Check the digits.", "Es menor que la primera lectura, {1}. Revisa los dígitos."),
"note_meter_title": ("Read your water meter again", "Lee otra vez tu medidor de agua"),
"note_meter_body": ("The leak test is done. Type the second reading to see the result.", "La prueba terminó. Escribe la segunda lectura para ver el resultado."),
"note_toilet_title": ("Look in the toilet bowl", "Mira la taza del inodoro"),
"note_toilet_body": ("10 minutes are over. Is the water in the bowl colored?", "Pasaron 10 minutos. ¿Tiene color el agua de la taza?"),
"channel": ("Test timers", "Relojes de las pruebas"),
# Result
"r_title": ("Result", "Resultado"),
"r_leak": ("Water is leaking", "Hay una fuga de agua"),
"r_leak_body": ("The meter counted {1} gallons in {2} with everything off.", "El medidor contó {1} galones en {2} con todo cerrado."),
"r_day": ("gallons a day", "galones al día"),
"r_month": ("gallons a month", "galones al mes"),
"r_cost": ("a month on the bill", "al mes en el recibo"),
"r_again": ("An ice maker or a softener can start by itself. Run the test once more to be sure.",
            "Una máquina de hielo o un suavizador puede encenderse solo. Repite la prueba para estar seguro."),
"r_none": ("No leak seen", "No se ve ninguna fuga"),
"r_none_body": ("The meter did not move in {1}.", "El medidor no se movió en {1}."),
"r_none_limit": ("You read it in steps of {1} gallons, so a leak slower than about {2} gallons a day would not show. Test for longer, or read one more digit if the meter has it.",
                 "Lo leíste en pasos de {1} galones, así que una fuga de menos de unos {2} galones al día no se vería. Haz una prueba más larga o lee un dígito más si el medidor lo tiene."),
"r_out": ("The leak is between the meter and the house", "La fuga está entre el medidor y la casa"),
"r_out_body": ("The main valve was shut and the meter still counted {1} gallons in {2}. That pipe is usually the homeowner's to repair, and some cities repair a part of it.",
               "La llave principal estaba cerrada y el medidor aún contó {1} galones en {2}. Esa tubería suele tocarle al dueño de la casa, y algunas ciudades reparan una parte."),
"r_in": ("The leak is inside the house", "La fuga está dentro de la casa"),
"r_in_body": ("With the main valve shut the meter did not move in {1}. The leak you measured before would have shown in that time, so it is behind the valve: check the toilets first, then the faucets.",
              "Con la llave principal cerrada el medidor no se movió en {1}. La fuga que mediste antes se habría visto en ese tiempo, así que está después de la llave: revisa primero los inodoros, luego las llaves."),
"r_open": ("The meter stood still", "El medidor no se movió"),
"r_open_body": ("That does not say yet which side a leak is on. Measure it with the main valve open first, then keep the valve shut long enough for a leak of that size to show.",
                "Eso todavía no dice de qué lado está una fuga. Mídela primero con la llave principal abierta y luego deja la llave cerrada el tiempo suficiente para que se vea una fuga de ese tamaño."),
"r_price": ("Counted at ${1} per 1,000 gallons, water and sewer.", "Calculado a ${1} por 1,000 galones, agua y drenaje."),
"r_price_change": ("Use my own price", "Usar mi propio precio"),
"r_price_title": ("Price per 1,000 gallons", "Precio por 1,000 galones"),
"r_price_note": ("$18.72 is the EPA's estimate of the average US home price for 2024, water and sewer together. Your bill shows yours.",
                 "$18.72 es la estimación de la EPA del precio medio para hogares de EE. UU. en 2024, agua y drenaje juntos. Tu recibo muestra el tuyo."),
"r_find": ("Find where it is", "Encontrar dónde está"),
"r_fix": ("Get it fixed", "Repararla"),
"r_repeat": ("Test again", "Repetir la prueba"),
"r_street": ("Who pays for this pipe", "Quién paga esta tubería"),
# Where
"w_title": ("Yard or house?", "¿Afuera o adentro?"),
"w_body": ("Shut the main valve where the water pipe enters the house. Leave the valve at the meter open. Then run the meter test again.",
           "Cierra la llave principal donde la tubería entra a la casa. Deja abierta la llave del medidor. Luego repite la prueba del medidor."),
"w_moves": ("The meter still moves: the leak is in the pipe under the yard.", "El medidor aún se mueve: la fuga está en la tubería bajo el patio."),
"w_still": ("The meter stands still: the leak is inside the house.", "El medidor se queda quieto: la fuga está dentro de la casa."),
"w_indoor": ("Is the meter itself indoors? Then it doesn't measure the pipe outside, and the leak it shows is inside.",
             "¿El medidor está adentro? Entonces no mide la tubería de afuera, y la fuga que muestra está adentro."),
"w_button": ("Test with the main valve shut", "Probar con la llave principal cerrada"),
"w_inside": ("Inside, check in this order", "Adentro, revisa en este orden"),
"w_i1": ("Toilets", "Inodoros"),
"w_i1b": ("The most common leak, and often silent.", "La fuga más común, y muchas veces no se oye."),
"w_i2": ("Faucets and showers", "Llaves y regaderas"),
"w_i2b": ("Count the drops to see what they cost.", "Cuenta las gotas para ver cuánto cuestan."),
"w_i3": ("Water heater", "Calentador de agua"),
"w_i3b": ("Look for water on the floor and at the end of the relief valve's pipe. It can be hot.",
          "Busca agua en el piso y al final del tubo de la válvula de alivio. Puede estar caliente."),
"w_i4": ("Under the floor", "Bajo el piso"),
"w_i4b": ("A warm spot, or the sound of water with everything off.", "Una zona tibia, o el sonido del agua con todo cerrado."),
# Toilet
"t_1": ("Take the lid off the tank.", "Quita la tapa del tanque."),
"t_2": ("Put a few drops of food coloring in the tank.", "Pon unas gotas de colorante de comida en el tanque."),
"t_3": ("Don't flush for 10 minutes.", "No bajes la palanca durante 10 minutos."),
"t_start": ("Start 10 minutes", "Iniciar 10 minutos"),
"t_wait": ("Don't flush yet", "Todavía no bajes la palanca"),
"t_look": ("Is the water in the bowl colored?", "¿Tiene color el agua de la taza?"),
"t_yes": ("This toilet leaks", "Este inodoro pierde agua"),
"t_yes_body": ("Water slips past the flapper, the rubber seal at the bottom of the tank. Many people change it themselves: take the old one to the store to match it. Flush now, so the color doesn't stain.",
               "El agua pasa por el sello de goma del fondo del tanque. Mucha gente lo cambia por su cuenta: lleva el viejo a la tienda para comprar uno igual. Baja la palanca ahora para que el color no manche."),
"t_no": ("This toilet holds", "Este inodoro no pierde"),
"t_no_body": ("No color in the bowl after 10 minutes. Flush it, then test the next one.", "Sin color en la taza después de 10 minutos. Baja la palanca y prueba el siguiente."),
"t_again": ("Test another toilet", "Probar otro inodoro"),
"t_epa": ("This is the EPA's own test for a leaking toilet.", "Es la prueba de la propia EPA para un inodoro con fuga."),
# Drip
"d_lede": ("Tap the button each time a drop falls. Ten drops are enough.", "Toca el botón cada vez que cae una gota. Diez gotas bastan."),
"d_tap": ("Drop", "Gota"),
"d_count": ("{1} drops counted", "{1} gotas contadas"),
"d_minute": ("drops a minute", "gotas por minuto"),
"d_day": ("gallons a day", "galones al día"),
"d_year": ("gallons a year", "galones al año"),
"d_basis": ("The US Geological Survey counts 15,140 drops to a gallon.", "El Servicio Geológico de EE. UU. cuenta 15,140 gotas por galón."),
"d_save": ("Save the result", "Guardar el resultado"),
"d_saved": ("Saved in Results", "Guardado en Resultados"),
"d_reset": ("Start over", "Empezar de nuevo"),
# Listen
"l_lede": ("Water under pressure hisses where it gets out. Turn off fans and radios, then hold the bottom of the phone flat on the wall, floor or pipe, the same way each time.",
           "El agua a presión silba por donde sale. Apaga ventiladores y radios, y apoya la parte de abajo del teléfono en la pared, el piso o la tubería, siempre igual."),
"l_start": ("Start listening", "Empezar a escuchar"),
"l_stop": ("Stop", "Parar"),
"l_level": ("Loudness", "Volumen"),
"l_save": ("Save this spot", "Guardar este punto"),
"l_hold": ("Hold still", "No lo muevas"),
"l_spot": ("Spot {1}", "Punto {1}"),
"l_loudest": ("Loudest", "El más fuerte"),
"l_how": ("Save a spot, move, save the next. The loudest spot is the nearest to the leak.", "Guarda un punto, muévete y guarda el siguiente. El más fuerte es el más cercano a la fuga."),
"l_limit": ("A phone hears a strong leak, not a slow one: a quiet wall proves nothing. The sound is measured on this phone and never recorded.",
            "Un teléfono oye una fuga fuerte, no una lenta: una pared silenciosa no prueba nada. El sonido se mide en este teléfono y nunca se graba."),
"l_clear": ("Clear the spots", "Borrar los puntos"),
"l_denied": ("The microphone is off for this app. Turn it on in the phone's settings.", "El micrófono está apagado para esta app. Actívalo en los ajustes del teléfono."),
"mic_why": ("To compare how loud a leak sounds from spot to spot. The sound is measured on this phone and never recorded.",
            "Para comparar qué tan fuerte suena una fuga de un punto a otro. El sonido se mide en este teléfono y nunca se graba."),
# Water now
"n_1": ("Shut off the main water valve. It is usually where the water pipe enters the house: in the basement, near the water heater, or beside the meter.",
        "Cierra la llave principal del agua. Suele estar donde la tubería entra a la casa: en el sótano, cerca del calentador o junto al medidor."),
"n_2": ("If water has reached outlets, cords or the electrical panel, turn off power to those rooms at the breaker, but only if you can reach the panel without standing in water.",
        "Si el agua llegó a enchufes, cables o el panel eléctrico, corta la luz de esos cuartos en el interruptor, pero solo si puedes llegar al panel sin pisar agua."),
"n_3": ("Open the lowest faucet in the house to drain the pipes.", "Abre la llave más baja de la casa para vaciar las tuberías."),
"n_4": ("Photograph the leak and every wet room before anything is moved. Your insurer will ask for them.", "Toma fotos de la fuga y de cada cuarto mojado antes de mover nada. Tu aseguradora las pedirá."),
"n_5": ("Lift rugs, electronics and furniture out of the water.", "Saca del agua alfombras, aparatos y muebles."),
"n_6": ("Start drying right away. The EPA says wet areas need to dry within 24 to 48 hours to prevent mold.", "Empieza a secar enseguida. La EPA dice que lo mojado debe secarse en 24 a 48 horas para evitar el moho."),
"n_danger": ("In danger, call 911.", "Si hay peligro, llama al 911."),
"n_help": ("Repair help on our website", "Ayuda para reparar en nuestro sitio"),
# Results
"h_empty_title": ("No tests yet", "Aún no hay pruebas"),
"h_empty": ("Your tests are kept here with the date, to show your water company, a plumber or your insurer.",
            "Tus pruebas se guardan aquí con la fecha, para mostrarlas a tu compañía de agua, a un plomero o a tu aseguradora."),
"h_share": ("Share my results", "Compartir mis resultados"),
"h_delete": ("Delete all", "Borrar todo"),
"h_delete_ask": ("Delete every saved result?", "¿Borrar todos los resultados guardados?"),
"h_meter_leak": ("Leak: {1} gallons a day", "Fuga: {1} galones al día"),
"h_meter_none": ("No leak seen in {1}", "Sin fuga visible en {1}"),
"h_shut": ("Meter test, main valve shut", "Prueba del medidor, llave principal cerrada"),
"h_toilet_leak": ("The toilet leaks", "El inodoro pierde agua"),
"h_toilet_none": ("The toilet holds", "El inodoro no pierde"),
"h_drip": ("{1} drops a minute, {2} gallons a day", "{1} gotas por minuto, {2} galones al día"),
"share_title": ("Water leak tests at my home", "Pruebas de fuga de agua en mi casa"),
"share_readings": ("{1} to {2} {3}, over {4}", "{1} a {2} {3}, en {4}"),
"share_foot": ("Made with Leak Detector, by WaterDamageRepair.Now", "Hecho con Detector de fugas, de WaterDamageRepair.Now"),
# Get it fixed
"f_lede": ("Each page opens in your browser, on waterdamagerepair.now.", "Cada página se abre en tu navegador, en waterdamagerepair.now."),
"f_plumber": ("Help with the repair", "Ayuda con la reparación"),
"f_plumber_b": ("A plumber for a leak in a pipe, a toilet or under the floor.", "Un plomero para una fuga en una tubería, un inodoro o bajo el piso."),
"f_bill": ("Money off your water bill", "Descuento en tu recibo de agua"),
"f_bill_b": ("What the 100 largest US cities take off after a leak, and by when to ask.", "Lo que descuentan tras una fuga las 100 ciudades más grandes de EE. UU., y hasta cuándo pedirlo."),
"f_street": ("Who pays for the pipe to the street", "Quién paga la tubería a la calle"),
"f_street_b": ("Which part is yours and which is the city's, in the 100 largest cities.", "Qué parte es tuya y cuál de la ciudad, en las 100 ciudades más grandes."),
"f_cost": ("What a leak under the floor costs", "Lo que cuesta una fuga bajo el piso"),
"f_cost_b": ("Finding it, digging it up or going around it.", "Encontrarla, excavar o rodearla."),
"f_insurance": ("What home insurance usually covers", "Lo que suele cubrir el seguro de casa"),
"f_insurance_b": ("Sudden leaks, slow leaks, and what to keep for the claim.", "Fugas súbitas, fugas lentas y qué guardar para el reclamo."),
"f_english": ("", "Página en inglés"),
"no_browser": ("No browser on this phone opens {1}", "Ningún navegador de este teléfono abre {1}"),
# About
"a_1": ("The meter test and the toilet test are the ones the US Environmental Protection Agency gives homeowners. This app keeps the time, does the arithmetic and saves the results.",
        "La prueba del medidor y la del inodoro son las que la Agencia de Protección Ambiental de EE. UU. da a los dueños de casa. Esta app lleva el tiempo, hace las cuentas y guarda los resultados."),
"a_2": ("It is not a measuring instrument, and it can miss a leak. A plumber with leak detection equipment finds what a phone can't.",
        "No es un instrumento de medición y puede pasar por alto una fuga. Un plomero con equipo de detección encuentra lo que un teléfono no puede."),
"a_3": ("No account, no ads, no tracking. Your readings, spots and results stay on this phone unless you share them.",
        "Sin cuenta, sin anuncios, sin rastreo. Tus lecturas, puntos y resultados se quedan en este teléfono, salvo que los compartas."),
"a_4": ("Made by WaterDamageRepair.Now. It is not an emergency service and not part of the EPA or any government agency.",
        "Hecha por WaterDamageRepair.Now. No es un servicio de emergencia ni parte de la EPA ni de ninguna agencia del gobierno."),
"a_write": ("Write to us", "Escríbenos"),
"a_privacy": ("Privacy policy", "Política de privacidad"),
"u_min": ("{1} min", "{1} min"),
"u_hour": ("{1} h", "{1} h"),
"u_hour_min": ("{1} h {2} min", "{1} h {2} min"),
"u_under": ("under {1}", "menos de {1}"),
}

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")


def android(text):
    text = text.replace("&", "&amp;").replace("<", "&lt;").replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("%", "%%" if "{" in text else "%")
    return re.sub(r"\{(\d)\}", r"%\1$s", text)


def iphone(text):
    text = text.replace("\\", "\\\\").replace('"', '\\"').replace("%", "%%" if "{" in text else "%")
    return re.sub(r"\{(\d)\}", r"%\1$@", text)


def main():
    for key, (en, es) in W.items():
        for text in (en, es):
            assert "\u2014" not in text, key
        assert sorted(re.findall(r"\{\d\}", en)) == sorted(re.findall(r"\{\d\}", es)), key
    for n, folder, lang in ((0, "values", "en"), (1, "values-es", "es")):
        path = f"{ROOT}/android/app/src/main/res/{folder}/strings.xml"
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w") as f:
            f.write('<?xml version="1.0" encoding="utf-8"?>\n<!-- Written by words/words.py. -->\n<resources>\n')
            f.writelines(f'    <string name="{k}">{android(v[n])}</string>\n' for k, v in W.items())
            f.write("</resources>\n")
        if os.path.isdir(f"{ROOT}/ios"):
            path = f"{ROOT}/ios/Resources/{lang}.lproj/Localizable.strings"
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w") as f:
                f.write("/* Written by words/words.py. */\n")
                f.writelines(f'"{k}" = "{iphone(v[n])}";\n' for k, v in W.items())
            with open(os.path.join(os.path.dirname(path), "InfoPlist.strings"), "w") as f:
                f.write("/* Written by words/words.py. */\n")
                f.write(f'"CFBundleDisplayName" = "{iphone(W["app_name"][n])}";\n"NSMicrophoneUsageDescription" = "{iphone(W["mic_why"][n])}";\n')
    print(len(W), "words written")


if __name__ == "__main__":
    main()
