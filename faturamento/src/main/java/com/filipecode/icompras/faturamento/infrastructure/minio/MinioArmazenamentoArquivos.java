package com.filipecode.icompras.faturamento.infrastructure.minio;

import com.filipecode.icompras.faturamento.application.port.out.ArmazenamentoArquivos;
import com.filipecode.icompras.faturamento.application.port.out.Arquivo;
import com.filipecode.icompras.faturamento.infrastructure.config.MinioProps;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class MinioArmazenamentoArquivos implements ArmazenamentoArquivos {

    private final MinioClient minioClient;
    private final MinioProps minioProps;

    @Override
    public void enviar(Arquivo arquivo) {
        try {
            var object = PutObjectArgs.builder()
                    .bucket(minioProps.getBucketName())
                    .object(arquivo.nome())
                    .stream(arquivo.conteudo(), arquivo.tamanho(), -1)
                    .contentType(arquivo.tipoConteudo())
                    .build();

            minioClient.putObject(object);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String obterUrl(String nome) {
        try {
            var object = GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(minioProps.getBucketName())
                    .object(nome)
                    .expiry(1, TimeUnit.HOURS)
                    .build();

            return minioClient.getPresignedObjectUrl(object);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
