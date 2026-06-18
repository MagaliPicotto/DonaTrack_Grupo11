package controller;

import services.DonanteService;

@RestController
@RequestMapping("/donantes")
public class controllerDonantes {
    private final DonanteService donanteService;
    @Autowired
    private DonanteRepository donanteRepository;
    
    @GetMapping("/{id}")
    public ResponseEntity<Donante> getDonanteById(@PathVariable int id) {
        Donante donante = donanteService.getDonanteById(id);
        if (donante != null) {
            return ResponseEntity.ok(donante);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}