#include <stdio.h>
#include <stdlib.h>
#include <math.h>
#include <string.h>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

#define OUTPUT_FILE "output.svg"
#define PADDING     20.0

/* Singolo segmento da disegnare */
typedef struct {
    double x1, y1;
    double x2, y2;
    double width;
    char color[64];
} Segment;

/* Stato globale della tartaruga */
static double x = 0.0;
static double y = 0.0;
static double angle = 0.0;          /* gradi: 0 = destra; in SVG +y scende */
static int pen_down = 1;            /* 1 = penna giù (disegna), 0 = penna su */
static char color[64] = "black";
static double pensize = 2.0;
static double rootsize = 16.0;

/* Buffer dinamico dei segmenti e bounding box */
static Segment *segments = NULL;
static size_t seg_count = 0;
static size_t seg_cap = 0; //massimo segmenti che puoi disegnare in quel momento poi si fa realloc se serve più memoria
static double min_x = 0.0, min_y = 0.0, max_x = 0.0, max_y = 0.0;
static int has_bounds = 0;

static void update_bounds(double px, double py) {
    if (!has_bounds) {
        min_x = max_x = px;
        min_y = max_y = py;
        has_bounds = 1;
    } else {
        if (px < min_x) min_x = px;
        if (px > max_x) max_x = px;
        if (py < min_y) min_y = py;
        if (py > max_y) max_y = py;
    }
}

static void add_segment(double x1, double y1, double x2, double y2,
                        const char *seg_color, double seg_width) {
    if (seg_count == seg_cap) {
        size_t new_cap = (seg_cap == 0) ? 64 : seg_cap * 2;
        Segment *tmp = (Segment *)realloc(segments, new_cap * sizeof(Segment));
        if (tmp == NULL) {
            fprintf(stderr, "Errore: memoria insufficiente per i segmenti SVG\n");
            return;
        }
        segments = tmp;
        seg_cap = new_cap;
    }

    Segment *s = &segments[seg_count++];
    s->x1 = x1;
    s->y1 = y1;
    s->x2 = x2;
    s->y2 = y2;
    s->width = seg_width;
    strncpy(s->color, seg_color, sizeof(s->color) - 1); //per evitare buffer overflow
    s->color[sizeof(s->color) - 1] = '\0';

    update_bounds(x1, y1);
    update_bounds(x2, y2);
}

void turtle_init(void){
    update_bounds(x, y);
}

void turtle_move(double distance) {
    double rad = angle * M_PI / 180.0;
    double new_x = x + distance * cos(rad);
    double new_y = y + distance * sin(rad);

    if (pen_down) {
        add_segment(x, y, new_x, new_y, color, pensize);
    }

    x = new_x;
    y = new_y;
}

void turtle_turn(double degrees) {
    angle += degrees;
}

void turtle_color(const char *new_color) {
    if (new_color == NULL) {
        return;
    }
    strncpy(color, new_color, sizeof(color) - 1);
    color[sizeof(color) - 1] = '\0';
}

void turtle_penup(void) {
    pen_down = 0;
}

void turtle_pendown(void) {
    pen_down = 1;
}

void turtle_pensize(double size) {
    if (size >= 0.0) {
        pensize = size;
    }
}

void turtle_rootsize(double size) {
    if (size > 0.0) {
        rootsize = size;
    }
}

void turtle_save(void) {
    FILE *svg_file = fopen(OUTPUT_FILE, "w");
    if (svg_file == NULL) {
        fprintf(stderr, "Errore: impossibile creare il file %s\n", OUTPUT_FILE);
        free(segments);
        segments = NULL;
        seg_count = 0;
        seg_cap = 0;
        return;
    }

    double vb_x = min_x - PADDING;
    double vb_y = min_y - PADDING;
    double width = (max_x - min_x) + 2.0 * PADDING;
    double height = (max_y - min_y) + 2.0 * PADDING;

    fprintf(svg_file, "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
    fprintf(svg_file,
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%.2f\" height=\"%.2f\" "
            "viewBox=\"%.2f %.2f %.2f %.2f\">\n",
            width, height, vb_x, vb_y, width, height);
    fprintf(svg_file,
            "  <rect x=\"%.2f\" y=\"%.2f\" width=\"%.2f\" height=\"%.2f\" fill=\"white\"/>\n",
            vb_x, vb_y, width, height);

    for (size_t i = 0; i < seg_count; i++) {
        Segment *s = &segments[i];
        fprintf(svg_file,
                "  <line x1=\"%.2f\" y1=\"%.2f\" x2=\"%.2f\" y2=\"%.2f\" "
                "stroke=\"%s\" stroke-width=\"%.2f\" stroke-linecap=\"round\"/>\n",
                s->x1, s->y1, s->x2, s->y2, s->color, s->width);
    }

    fprintf(svg_file, "</svg>\n");
    fclose(svg_file);

    free(segments);
    segments = NULL;
    seg_count = 0;
    seg_cap = 0;
}